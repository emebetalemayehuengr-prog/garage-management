import subscriptionPlanRepository from '../repositories/subscriptionPlanRepository.js';
import { ConflictError, NotFoundError, ValidationError } from '../middleware/errorHandler.js';

export class SubscriptionPlanService {
  async getAllPlans() {
    return subscriptionPlanRepository.getActive();
  }

  async getPlanById(id) {
    const plan = await subscriptionPlanRepository.getById(id);
    if (!plan) {
      throw new NotFoundError('Subscription plan not found');
    }
    return plan;
  }

  async createPlan(planData) {
    const existing = await subscriptionPlanRepository.getByName(planData.name);
    if (existing) {
      throw new ConflictError('A plan with this name already exists');
    }

    const plan = {
      ...planData,
      price: Number(planData.price),
      currency: planData.currency || 'ETB',
      isActive: planData.isActive !== false,
      isPopular: planData.isPopular || false,
      limits: planData.limits || {
        maxCustomers: 10,
        maxJobCards: 5,
        maxMechanics: 1,
        maxVehicles: 20,
      },
      features: planData.features || [],
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString(),
    };

    return subscriptionPlanRepository.create(plan);
  }

  async updatePlan(id, updates) {
    const plan = await subscriptionPlanRepository.getById(id);
    if (!plan) {
      throw new NotFoundError('Subscription plan not found');
    }

    if (updates.name && updates.name !== plan.name) {
      const existing = await subscriptionPlanRepository.getByName(updates.name);
      if (existing) {
        throw new ConflictError('A plan with this name already exists');
      }
    }

    const updated = {
      ...plan,
      ...updates,
      price: updates.price !== undefined ? Number(updates.price) : plan.price,
      currency: updates.currency || plan.currency,
      updatedAt: new Date().toISOString(),
    };

    return subscriptionPlanRepository.update(id, updated);
  }

  async deletePlan(id) {
    const plan = await subscriptionPlanRepository.getById(id);
    if (!plan) {
      throw new NotFoundError('Subscription plan not found');
    }

    return subscriptionPlanRepository.delete(id);
  }
}

export default new SubscriptionPlanService();
