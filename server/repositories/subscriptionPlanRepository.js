import BaseRepository from './baseRepository.js';

export class SubscriptionPlanRepository extends BaseRepository {
  constructor() {
    super('subscription_plans');
  }

  async getActive() {
    const items = await this.getAll();
    return items.filter((plan) => plan.isActive);
  }

  async getByName(name) {
    const items = await this.getAll();
    return items.find((plan) => plan.name === name);
  }
}

export default new SubscriptionPlanRepository();
