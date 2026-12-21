import db from '../database/db.js';
import { NotFoundError, ValidationError } from '../middleware/errorHandler.js';

const VALID_STATUSES = ['pending', 'sent', 'failed'];

export class EmailService {
  async getEmailOutbox() {
    return db.getAll('email_outbox').sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt));
  }

  async getPendingEmails() {
    return db.getAll('email_outbox').filter((e) => e.status === 'pending');
  }

  async getEmailById(id) {
    const email = db.getById('email_outbox', Number(id));
    if (!email) {
      throw new NotFoundError('Email not found');
    }
    return email;
  }

  async sendEmail(id) {
    const email = db.getById('email_outbox', Number(id));
    if (!email) {
      throw new NotFoundError('Email not found');
    }

    if (email.status !== 'pending') {
      throw new ValidationError(`Email is already ${email.status}`);
    }

    // Simulate email delivery. In production, integrate with an SMTP provider
    // (SendGrid, Mailgun, Amazon SES, etc.) here using SMTP_TRANSPORT credentials.
    const sent = await this.deliver(email);

    const updated = {
      ...email,
      status: sent ? 'sent' : 'failed',
      sentAt: sent ? new Date().toISOString() : null,
      errorMessage: sent ? null : 'Delivery failed',
    };

    return db.update('email_outbox', Number(id), updated);
  }

  async sendAllPending() {
    const pending = await this.getPendingEmails();
    const results = [];
    for (const email of pending) {
      try {
        const updated = await this.sendEmail(email.id);
        results.push({ id: email.id, status: updated.status });
      } catch (err) {
        results.push({ id: email.id, status: 'failed', error: err.message });
      }
    }
    return results;
  }

  async retryFailed(id) {
    const email = db.getById('email_outbox', Number(id));
    if (!email) {
      throw new NotFoundError('Email not found');
    }
    if (email.status !== 'failed') {
      throw new ValidationError('Only failed emails can be retried');
    }
    return this.sendEmail(id);
  }

  async deliver(email) {
    // Simulate delivery: log to console and mark sent.
    // Replace with real SMTP transport in production.
    // eslint-disable-next-line no-console
    console.log(`[EMAIL] To: ${email.to}\nSubject: ${email.subject}\n---\n${email.body}\n---`);
    return true;
  }
}

export default new EmailService();
