import registrationRequestRepository from '../repositories/registrationRequestRepository.js';
import subscriptionPlanRepository from '../repositories/subscriptionPlanRepository.js';
import db from '../database/db.js';
import { logAudit } from '../utils/audit.js';
import {
  ConflictError,
  NotFoundError,
  ValidationError,
} from '../middleware/errorHandler.js';

const VALID_STATUSES = [
  'pending_verification',
  'payment_verified',
  'pending_admin_approval',
  'approved',
  'rejected',
  'verification_failed',
  'active',
  'suspended',
  'expired',
];

export class RegistrationService {
  async createRegistration(registrationData) {
    // Check for duplicate email
    const existingEmail = await registrationRequestRepository.getByEmail(registrationData.email);
    if (existingEmail) {
      throw new ConflictError('An application with this email already exists');
    }

    // Check for duplicate transaction reference
    if (registrationData.transactionReference) {
      const existingTxn = await registrationRequestRepository.getByTransactionReference(
        registrationData.transactionReference
      );
      if (existingTxn) {
        throw new ConflictError('This transaction reference has already been used');
      }
    }

    // Validate plan exists
    const planIdNum = Number(registrationData.planId);
    const plan = await subscriptionPlanRepository.getById(planIdNum);
    if (!plan || !plan.isActive) {
      throw new NotFoundError('Invalid or inactive subscription plan');
    }

    const registration = {
      ...registrationData,
      planId: planIdNum,
      planName: plan.name,
      planPrice: plan.price,
      status: 'pending_verification',
      submittedAt: new Date().toISOString(),
      updatedAt: new Date().toISOString(),
      verificationAttempts: 0,
      paymentVerified: false,
      approvedAt: null,
      approvedBy: null,
      rejectionReason: null,
      emailSent: false,
      accountCreated: false,
    };

    return registrationRequestRepository.create(registration);
  }

  async getAllRegistrations() {
    return registrationRequestRepository.getAll();
  }

  async getRegistrationsByStatus(status) {
    if (!VALID_STATUSES.includes(status)) {
      throw new ValidationError(`Invalid status: ${status}`);
    }
    return registrationRequestRepository.getByStatus(status);
  }

  async getRegistrationById(id) {
    const registration = await registrationRequestRepository.getById(id);
    if (!registration) {
      throw new NotFoundError('Registration not found');
    }
    return registration;
  }

  async updateRegistrationStatus(id, status, updates = {}) {
    if (!VALID_STATUSES.includes(status)) {
      throw new ValidationError(`Invalid status: ${status}`);
    }

    const registration = await registrationRequestRepository.getById(id);
    if (!registration) {
      throw new NotFoundError('Registration not found');
    }

    const updated = {
      ...registration,
      status,
      updatedAt: new Date().toISOString(),
      ...updates,
    };

    if (status === 'approved') {
      updated.approvedAt = new Date().toISOString();
      updated.accountCreated = true;

      if (!registration.accountCreated) {
        const provisioned = await this.provisionCustomerAccount(registration);
        updated.customerUserId = provisioned.userId;
        updated.customerUsername = provisioned.username;
      }
    }

    if (status === 'rejected') {
      updated.rejectionReason = updates.rejectionReason || 'No reason provided';
    }

    return registrationRequestRepository.update(id, updated);
  }

  async recordVerificationAttempt(id, result) {
    const registration = await registrationRequestRepository.getById(id);
    if (!registration) {
      throw new NotFoundError('Registration not found');
    }

    const updated = {
      ...registration,
      verificationAttempts: (registration.verificationAttempts || 0) + 1,
      updatedAt: new Date().toISOString(),
    };

    if (result === 'success') {
      updated.paymentVerified = true;
      updated.status = 'payment_verified';
    } else if (result === 'failed') {
      updated.status = 'verification_failed';
    }

    return registrationRequestRepository.update(id, updated);
  }

  async changePlan(id, newPlanId) {
    const registration = await registrationRequestRepository.getById(id);
    if (!registration) {
      throw new NotFoundError('Registration not found');
    }

    const plan = await subscriptionPlanRepository.getById(Number(newPlanId));
    if (!plan || !plan.isActive) {
      throw new NotFoundError('Invalid or inactive subscription plan');
    }

    if (Number(registration.planId) === Number(newPlanId)) {
      throw new ValidationError('Already subscribed to this plan');
    }

    const updated = {
      ...registration,
      planId: Number(newPlanId),
      planName: plan.name,
      planPrice: plan.price,
      status: 'pending_verification',
      paymentVerified: false,
      verificationAttempts: 0,
      receiptLink: '',
      transactionReference: null,
      updatedAt: new Date().toISOString(),
      upgradedAt: new Date().toISOString(),
      previousPlanId: registration.planId,
      previousPlanName: registration.planName,
    };

    return registrationRequestRepository.update(id, updated);
  }

  async verifyPayment(id) {
    const registration = await registrationRequestRepository.getById(id);
    if (!registration) {
      throw new NotFoundError('Registration not found');
    }

    if (registration.paymentVerified) {
      return registration;
    }

    const receiptUrl = registration.receiptLink;
    if (!receiptUrl) {
      throw new ValidationError('No receipt link provided for this registration');
    }

    // Extract transaction reference from receipt URL
    const txnMatch = receiptUrl.match(/transactioninfo\.ethiotelecom\.et\/receipt\/([A-Za-z0-9]+)/);
    if (!txnMatch) {
      throw new ValidationError('Receipt link is not a valid Ethio Telecom receipt URL');
    }

    const transactionReference = txnMatch[1];

    // Call Ethio Telecom receipt verification service
    let verified = false;
    let verifiedAmount = null;
    let verifiedRecipient = null;
    let verifiedDate = null;

    try {
      const response = await fetch(
        `https://transactioninfo.ethiotelecom.et/receipt/${transactionReference}`,
        { method: 'GET', headers: { Accept: 'application/json' } }
      );

      if (response.ok) {
        const data = await response.json();
        verified = data.status === 'success' || data.verified === true;
        verifiedAmount = data.amount || data.price || null;
        verifiedRecipient = data.recipient || data.recipientName || null;
        verifiedDate = data.date || data.transactionDate || null;
      }
    } catch {
      // External service unreachable — mark as unverified, admin can manually verify
      verified = false;
    }

    const updated = {
      ...registration,
      verificationAttempts: (registration.verificationAttempts || 0) + 1,
      updatedAt: new Date().toISOString(),
      paymentVerified: verified,
      transactionReference: registration.transactionReference || transactionReference,
      verifiedAmount,
      verifiedRecipient,
      verifiedDate,
      verifiedAt: verified ? new Date().toISOString() : null,
    };

    if (verified) {
      updated.status = 'payment_verified';
    } else {
      updated.status = 'verification_failed';
    }

    return registrationRequestRepository.update(id, updated);
  }

  async provisionCustomerAccount(registration) {
    const allUsers = db.getAll('users');

    // Generate a base username from email or organization name
    const baseName = (registration.email || registration.organizationName || 'customer')
      .toLowerCase()
      .replace(/[^a-z0-9]/g, '')
      .slice(0, 12);
    let username = baseName || 'customer';
    let counter = 1;
    while (allUsers.find((u) => u.username === username)) {
      username = `${baseName}${counter}`;
      counter += 1;
    }

    // Generate a temporary password
    const password = Math.random().toString(36).slice(-10) + 'A1!';

    const newUser = await db.create('users', {
      username,
      password,
      role: 'customer',
      name: registration.fullName,
      email: registration.email,
      phone: registration.phoneNumber,
      status: 'active',
      forcePasswordChange: true,
      createdAt: new Date().toISOString(),
    });

    // Record in email outbox so credentials can be delivered
    await db.create('email_outbox', {
      to: registration.email,
      subject: 'Your Garage Management Account Credentials',
      body: `Hello ${registration.fullName},\n\nYour subscription to "${registration.planName}" has been approved.\n\nLogin credentials:\nUsername: ${username}\nPassword: ${password}\n\nPlease change your password after first login.\n\nThank you,`,
      status: 'pending',
      createdAt: new Date().toISOString(),
    });

    return {
      userId: newUser.id,
      username,
      password,
    };
  }

  async deleteRegistration(id) {
    const registration = await registrationRequestRepository.getById(id);
    if (!registration) {
      throw new NotFoundError('Registration not found');
    }

    return registrationRequestRepository.delete(id);
  }

  async getPendingCount() {
    const pending = await registrationRequestRepository.getPending();
    return pending.length;
  }

  async getStats() {
    const all = await registrationRequestRepository.getAll();
    const stats = {};
    for (const status of VALID_STATUSES) {
      stats[status] = all.filter((r) => r.status === status).length;
    }
    stats.total = all.length;
    return stats;
  }
}

export default new RegistrationService();
