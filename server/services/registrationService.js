import registrationRequestRepository from '../repositories/registrationRequestRepository.js';
import subscriptionPlanRepository from '../repositories/subscriptionPlanRepository.js';
import db from '../database/db.js';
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
    const plan = await subscriptionPlanRepository.getById(registrationData.planId);
    if (!plan || !plan.isActive) {
      throw new NotFoundError('Invalid or inactive subscription plan');
    }

    const registration = {
      ...registrationData,
      planId: Number(registrationData.planId),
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
