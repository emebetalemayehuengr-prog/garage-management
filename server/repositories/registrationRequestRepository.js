import BaseRepository from './baseRepository.js';

export class RegistrationRequestRepository extends BaseRepository {
  constructor() {
    super('registration_requests');
  }

  async getByStatus(status) {
    const items = await this.getAll();
    return items.filter((r) => r.status === status);
  }

  async getByEmail(email) {
    const items = await this.getAll();
    return items.find((r) => r.email === email);
  }

  async getByTransactionReference(transactionReference) {
    const items = await this.getAll();
    return items.find((r) => r.transactionReference === transactionReference);
  }

  async getPending() {
    return this.getByStatus('pending_verification');
  }

  async getVerified() {
    return this.getByStatus('payment_verified');
  }

  async getApproved() {
    return this.getByStatus('approved');
  }

  async getRejected() {
    return this.getByStatus('rejected');
  }
}

export default new RegistrationRequestRepository();
