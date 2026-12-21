import db from '../database/db.js';

export class JobCardService {
  async getAllJobCards(userId = null) {
    let jobCards = db.getAll('job_cards');

    if (userId) {
      jobCards = jobCards.filter((jc) => jc.ownerId === userId);
    }

    return jobCards.sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt));
  }

  async getJobCardById(id) {
    const jobCard = db.getById('job_cards', id);
    if (!jobCard) {
      throw new Error('Job card not found');
    }
    return jobCard;
  }

  async createJobCard(jobCardData) {
    const vehicle = db.getById('vehicles', jobCardData.vehicleId);
    if (!vehicle) {
      throw new Error('Vehicle not found');
    }

    const newJobCard = await db.create('job_cards', jobCardData);
    return newJobCard;
  }

  async updateJobCard(id, updates) {
    const existingJobCard = db.getById('job_cards', id);
    if (!existingJobCard) {
      throw new Error('Job card not found');
    }

    const oldMechanicId = existingJobCard.mechanicId;

    const updatedJobCard = await db.update('job_cards', id, updates);

    if (updates.mechanicId !== undefined && updates.mechanicId !== oldMechanicId) {
      if (oldMechanicId) {
        await this.decrementMechanicJobCount(oldMechanicId);
      }
      if (updates.mechanicId) {
        await this.incrementMechanicJobCount(updates.mechanicId);
      }
    }

    const completionAlreadyNotified = db
      .getAll('notifications')
      .some((item) => item.type === 'job_completed' && item.jobCardId === id);
    if (
      updates.status === 'quality_check' &&
      existingJobCard.status !== 'quality_check' &&
      !completionAlreadyNotified
    ) {
      const vehicle = db.getById('vehicles', existingJobCard.vehicleId);
      const customer = vehicle ? db.getById('customers', vehicle.customerId) : null;
      const vehicleName = vehicle
        ? `${vehicle.manufacturer || ''} ${vehicle.model || ''}`.trim() || vehicle.plateNumber
        : 'vehicle';
      const body = `Job #${id} for ${vehicleName} has been completed by the mechanic and is ready for quality check.`;

      await db.create('notifications', {
        type: 'job_completed',
        title: 'Repair completed',
        body,
        jobCardId: id,
        ownerId: existingJobCard.ownerId,
        customerId: customer?.id || vehicle?.customerId || null,
        customerName: customer?.name || null,
        customerPhone: customer?.phone || null,
        customerEmail: customer?.email || null,
        readBy: [],
        createdAt: new Date().toISOString(),
      });

      if (existingJobCard.mechanicId) {
        await this.decrementMechanicJobCount(existingJobCard.mechanicId);
      }
    }
    return updatedJobCard;
  }

  async incrementMechanicJobCount(mechanicId) {
    const mechanic = db.getById('mechanics', mechanicId);
    if (!mechanic) return;
    const currentCount = mechanic.currentJobCount || 0;
    const maxJobs = mechanic.maxConcurrentJobs || 3;
    const newCount = currentCount + 1;
    const status = newCount >= maxJobs ? 'busy' : 'available';
    await db.update('mechanics', mechanicId, { currentJobCount: newCount, status });
  }

  async decrementMechanicJobCount(mechanicId) {
    const mechanic = db.getById('mechanics', mechanicId);
    if (!mechanic) return;
    const currentCount = Math.max(0, (mechanic.currentJobCount || 0) - 1);
    const status = currentCount === 0 ? 'available' : 'busy';
    await db.update('mechanics', mechanicId, { currentJobCount: currentCount, status });
  }

  async assignMechanic(jobCardId, mechanicId) {
    const jobCard = db.getById('job_cards', jobCardId);
    if (!jobCard) {
      throw new Error('Job card not found');
    }

    const mechanic = db.getById('mechanics', mechanicId);
    if (!mechanic) {
      throw new Error('Mechanic not found');
    }

    const currentCount = mechanic.currentJobCount || 0;
    const maxJobs = mechanic.maxConcurrentJobs || 3;
    if (currentCount >= maxJobs) {
      throw new Error('Mechanic has reached maximum concurrent jobs');
    }

    if (jobCard.mechanicId && jobCard.mechanicId !== mechanicId) {
      await this.decrementMechanicJobCount(jobCard.mechanicId);
    }

    const updatedJobCard = await db.update('job_cards', jobCardId, {
      mechanicId,
      status: 'assigned',
    });

    await this.incrementMechanicJobCount(mechanicId);

    return updatedJobCard;
  }

  async releaseMechanic(mechanicId) {
    await this.decrementMechanicJobCount(mechanicId);
    return { message: 'Mechanic released' };
  }

  async getJobCardsByMechanic(mechanicId) {
    const jobCards = db.getAll('job_cards');
    return jobCards.filter((jc) => jc.mechanicId === mechanicId);
  }

  async getJobCardsByOwner(ownerId) {
    const jobCards = db.getAll('job_cards');
    return jobCards.filter((jc) => jc.ownerId === ownerId);
  }
}

export default new JobCardService();
