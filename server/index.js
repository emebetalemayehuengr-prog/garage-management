import 'dotenv/config';
import express from 'express';
import cors from 'cors';
import helmet from 'helmet';
import bodyParser from 'body-parser';
import rateLimit from 'express-rate-limit';
import { fileURLToPath } from 'url';
import { dirname, join } from 'path';
import fs from 'fs';
import winston from 'winston';
import swaggerUi from 'swagger-ui-express';
import swaggerJsdoc from 'swagger-jsdoc';
import db, { getDatabaseStatus, initDatabase } from './database/db.js';
import {
  authenticateToken,
  requireRole,
  requireOwnerOrAdmin,
  requireOwnerOrAdminOrMechanic,
  requireOwnerOrAdminOrFinance,
  requireOwnerOrAdminOrMechanicOrFinance,
} from './middleware/auth.js';
import { validate, sanitizeInput } from './middleware/validation.js';
import { errorHandler, notFoundHandler, asyncHandler, ValidationError } from './middleware/errorHandler.js';
import { logAudit } from './utils/audit.js';
import {
  authService,
  customerService,
  vehicleService,
  jobCardService,
  mechanicService,
  inventoryService,
  billingService,
  appointmentService,
  serviceRecordService,
  companyProfileService,
  subscriptionPlanService,
  registrationService,
  emailService,
} from './services/index.js';

await initDatabase();

const logger = winston.createLogger({
  level: process.env.LOG_LEVEL || 'info',
  format: winston.format.combine(winston.format.timestamp(), winston.format.json()),
  transports: [
    new winston.transports.Console({
      format: winston.format.combine(winston.format.colorize(), winston.format.simple()),
    }),
  ],
});

const swaggerOptions = {
  definition: {
    openapi: '3.0.0',
    info: {
      title: 'Garage Management API',
      version: '1.0.0',
      description: 'API for garage management system',
    },
    servers: [
      {
        url: process.env.API_URL || 'http://localhost:3001',
        description: 'Development server',
      },
    ],
    components: {
      securitySchemes: {
        bearerAuth: {
          type: 'http',
          scheme: 'bearer',
          bearerFormat: 'JWT',
        },
      },
    },
  },
  apis: ['./server/index.js'],
};

const swaggerDocs = swaggerJsdoc(swaggerOptions);

const app = express();
const PORT = process.env.PORT || 3001;
const __dirname = dirname(fileURLToPath(import.meta.url));

const distPath = join(__dirname, '..', 'dist');
const indexPath = join(distPath, 'index.html');

// Security middleware
app.use(
  helmet({
    contentSecurityPolicy: {
      directives: {
        defaultSrc: ["'self'"],
        styleSrc: ["'self'", "'unsafe-inline'"],
        scriptSrc: ["'self'"],
        imgSrc: ["'self'", 'data:', 'https:'],
      },
    },
  })
);

// CORS configuration
const configuredOrigins = process.env.ALLOWED_ORIGINS
  ? process.env.ALLOWED_ORIGINS.split(',').map((origin) => origin.trim())
  : ['http://localhost:5173', 'http://localhost:3000', 'http://127.0.0.1:5173'];
const allowedOrigins = [
  ...configuredOrigins,
  'https://garage-management-1h9b.onrender.com',
  process.env.RENDER_EXTERNAL_URL,
].filter(Boolean);

app.use(
  '/api/v1',
  cors({
    origin: (origin, callback) => {
      if (!origin) return callback(null, true);

      if (allowedOrigins.indexOf(origin) !== -1 || process.env.NODE_ENV === 'development') {
        callback(null, true);
      } else {
        const error = new Error('Origin is not allowed');
        error.statusCode = 403;
        callback(error);
      }
    },
    credentials: true,
    methods: ['GET', 'POST', 'PUT', 'DELETE', 'OPTIONS'],
    allowedHeaders: ['Content-Type', 'Authorization'],
  })
);

// Rate limiting
const authLimiter = rateLimit({
  windowMs: 5 * 60 * 1000,
  max: 50,
  message: { error: 'Too many failed login attempts. Please try again in 5 minutes.' },
  standardHeaders: true,
  legacyHeaders: false,
  skipSuccessfulRequests: true,
});

const generalLimiter = rateLimit({
  windowMs: 15 * 60 * 1000,
  max: 200,
  message: 'Too many requests, please try again later',
  standardHeaders: true,
  legacyHeaders: false,
  skip: (req) => !req.path.startsWith('/api/'),
});

// Mechanic photos are sent as resized base64 data URLs. Keep a bounded limit that
// accommodates those images while preventing unbounded JSON request bodies.
app.use(bodyParser.json({ limit: '2mb' }));
app.use(sanitizeInput);
app.use(generalLimiter);

const getUserId = (req) => {
  if (req.user?.role === 'owner') return Number(req.user.id);
  if (req.user?.ownerId) return Number(req.user.ownerId);
  return null;
};

const matchesOwner = (row, userId) => {
  if (!userId) return true;
  return row.ownerId === userId;
};

const withTenant = (req) => ({ ...req.body, ownerId: getUserId(req) });

const requireTenantRecord = (table) => (req, res, next) => {
  const row = db.getById(table, Number(req.params.id));
  if (!row) return res.status(404).json({ error: 'Record not found' });
  if (!matchesOwner(row, getUserId(req))) {
    return res.status(403).json({ error: "You cannot access another garage's data" });
  }
  next();
};

const requireTenantReferences = (references) => (req, res, next) => {
  const tenantId = getUserId(req);
  for (const [field, table] of Object.entries(references)) {
    const id = req.body[field];
    if (id === undefined || id === null) continue;
    const row = db.getById(table, Number(id));
    if (!row || !matchesOwner(row, tenantId)) {
      return res.status(400).json({ error: `Invalid ${field} for this garage` });
    }
  }
  next();
};

const DEBUG = process.env.DEBUG === 'true' || process.env.NODE_ENV !== 'production';

const logRequest = (req, action) => {
  if (!DEBUG) return;
  const userId = getUserId(req);
  logger.debug(`[API] ${req.method} ${req.path} | user=${userId || 'anon'} | ${action}`);
};

const sanitize = (obj) => {
  if (!obj || typeof obj !== 'object') return obj;
  const sanitized = { ...obj };
  if (sanitized.password) sanitized.password = '***';
  if (sanitized.ownerId !== undefined) sanitized.ownerId = Number(sanitized.ownerId);
  return sanitized;
};

app.use((req, res, next) => {
  logger.info(`${req.method} ${req.path}`);
  next();
});

if (DEBUG) {
  app.use((req, res, next) => {
    const originalJson = res.json;
    res.json = (body) => {
      logRequest(req, `-> ${JSON.stringify(sanitize(body)).substring(0, 200)}`);
      return originalJson.call(res, body);
    };
    next();
  });
}

app.get('/api/v1/health', (req, res) => {
  res.json({
    status: 'ok',
    message: 'Garage Management API is running',
    version: '1.0.0',
    database: getDatabaseStatus(),
  });
});

app.use('/api/v1/docs', swaggerUi.serve, swaggerUi.setup(swaggerDocs));

app.post(
  '/api/v1/login',
  authLimiter,
  validate('login'),
  asyncHandler(async (req, res) => {
    const { username, password } = req.body;
    logRequest(req, `login attempt for username=${req.body?.username || 'missing'}`);

    const result = await authService.login(username, password);
    res.json(result);
  })
);

app.post(
  '/api/v1/auth/change-password',
  authenticateToken,
  asyncHandler(async (req, res) => {
    const { currentPassword, newPassword } = req.body;
    if (!currentPassword || !newPassword) {
      throw new ValidationError('Current password and new password are required');
    }
    const updatedUser = await authService.changePassword(
      Number(req.user.id),
      currentPassword,
      newPassword
    );
    res.json(updatedUser);
  })
);

console.log(`Starting server on port ${PORT}`);
console.log(`Dist path: ${distPath}`);
console.log(`Index path: ${indexPath}`);

app.get(
  '/api/v1/users',
  authenticateToken,
  requireOwnerOrAdmin,
  asyncHandler(async (req, res) => {
    logRequest(req, 'list users');
    const users = await authService.getAllUsers(req.user);
    res.json(users);
  })
);

app.post(
  '/api/v1/users',
  authenticateToken,
  requireOwnerOrAdmin,
  validate('user'),
  asyncHandler(async (req, res) => {
    logRequest(
      req,
      `create user name=${req.body?.name || 'missing'} role=${req.body?.role || 'missing'}`
    );
    const user = await authService.createUser(req.user, req.body);
    const { password, ...rest } = user;
    res.json(rest);
  })
);

app.put(
  '/api/v1/users/:id',
  authenticateToken,
  requireOwnerOrAdmin,
  asyncHandler(async (req, res) => {
    logRequest(req, `update user id=${req.params.id}`);
    const user = await authService.updateUser(req.user, Number(req.params.id), req.body);
    const { password, ...rest } = user;
    res.json(rest);
  })
);

app.delete(
  '/api/v1/users/:id',
  authenticateToken,
  requireOwnerOrAdmin,
  asyncHandler(async (req, res) => {
    logRequest(req, `delete user id=${req.params.id}`);
    await authService.deleteUser(req.user, Number(req.params.id));
    res.json({ message: 'User deleted' });
  })
);

app.get(
  '/api/v1/customers',
  authenticateToken,
  requireOwnerOrAdminOrMechanic,
  asyncHandler(async (req, res) => {
    logRequest(req, 'list customers');
    const userId = getUserId(req);
    const customers = await customerService.getAllCustomers(userId);
    res.json(customers);
  })
);

app.post(
  '/api/v1/customers',
  authenticateToken,
  requireOwnerOrAdmin,
  validate('customer'),
  asyncHandler(async (req, res) => {
    logRequest(req, `create customer name=${req.body?.name || 'missing'}`);
    const customer = await customerService.createCustomer(withTenant(req));
    res.json(customer);
  })
);

app.put(
  '/api/v1/customers/:id',
  authenticateToken,
  requireOwnerOrAdmin,
  requireTenantRecord('customers'),
  asyncHandler(async (req, res) => {
    logRequest(req, `update customer id=${req.params.id}`);
    const customer = await customerService.updateCustomer(Number(req.params.id), req.body);
    res.json(customer);
  })
);

app.delete(
  '/api/v1/customers/:id',
  authenticateToken,
  requireOwnerOrAdmin,
  requireTenantRecord('customers'),
  asyncHandler(async (req, res) => {
    logRequest(req, `delete customer id=${req.params.id}`);
    const result = await customerService.deleteCustomer(Number(req.params.id));
    res.json(result);
  })
);

app.get(
  '/api/v1/vehicles',
  authenticateToken,
  requireOwnerOrAdminOrMechanic,
  asyncHandler(async (req, res) => {
    logRequest(req, 'list vehicles');
    const userId = getUserId(req);
    const vehicles = await vehicleService.getAllVehicles(userId);
    res.json(vehicles);
  })
);

app.post(
  '/api/v1/vehicles',
  authenticateToken,
  requireOwnerOrAdmin,
  validate('vehicle'),
  requireTenantReferences({ customerId: 'customers' }),
  asyncHandler(async (req, res) => {
    logRequest(req, `create vehicle plate=${req.body?.plateNumber || 'missing'}`);
    const vehicle = await vehicleService.createVehicle(withTenant(req));
    res.json(vehicle);
  })
);

app.put(
  '/api/v1/vehicles/:id',
  authenticateToken,
  requireOwnerOrAdmin,
  requireTenantRecord('vehicles'),
  asyncHandler(async (req, res) => {
    logRequest(req, `update vehicle id=${req.params.id}`);
    const vehicle = await vehicleService.updateVehicle(Number(req.params.id), req.body);
    res.json(vehicle);
  })
);

app.delete(
  '/api/v1/vehicles/:id',
  authenticateToken,
  requireOwnerOrAdmin,
  requireTenantRecord('vehicles'),
  asyncHandler(async (req, res) => {
    logRequest(req, `delete vehicle id=${req.params.id}`);
    const result = await vehicleService.deleteVehicle(Number(req.params.id));
    res.json(result);
  })
);

app.get(
  '/api/v1/job-cards',
  authenticateToken,
  requireRole('owner', 'admin', 'mechanic', 'finance', 'inventory_manager'),
  asyncHandler(async (req, res) => {
    logRequest(req, 'list job cards');
    const userId = getUserId(req);
    const jobCards = await jobCardService.getAllJobCards(userId);
    const visibleJobCards =
      req.user.role === 'mechanic'
        ? jobCards.filter((jobCard) => jobCard.mechanicId === req.user.mechanicId)
        : (req.user.role === 'finance' || req.user.role === 'inventory_manager')
        ? jobCards.filter((jobCard) => jobCard.status === 'ready_for_invoicing')
        : jobCards;
    res.json(visibleJobCards);
  })
);

app.post(
  '/api/v1/job-cards',
  authenticateToken,
  requireRole('owner'),
  validate('jobCard'),
  requireTenantReferences({ vehicleId: 'vehicles', mechanicId: 'mechanics' }),
  asyncHandler(async (req, res) => {
    logRequest(req, `create job card vehicleId=${req.body?.vehicleId || 'missing'}`);
    const jobCard = await jobCardService.createJobCard(withTenant(req));
    res.json(jobCard);
  })
);

app.put(
  '/api/v1/job-cards/:id',
  authenticateToken,
  requireOwnerOrAdminOrMechanicOrFinance,
  (req, res, next) => {
    const jobCard = db.getById('job_cards', Number(req.params.id));
    if (req.user.role === 'mechanic') {
      if (!jobCard || jobCard.mechanicId !== req.user.mechanicId) {
        return res
          .status(403)
          .json({ error: 'Mechanics can only update their assigned job cards' });
      }
      const allowedFields = Object.keys(req.body || {}).every((field) => field === 'status');
      const allowedStatuses = ['repairing', 'quality_check'];
      if (!allowedFields || !allowedStatuses.includes(req.body?.status)) {
        return res.status(403).json({ error: 'Mechanics can only start or complete repairs' });
      }
    }
    if (req.user.role === 'finance') {
      // Finance can only update status to 'invoiced'
      if (req.body?.status !== 'invoiced') {
        return res.status(403).json({ error: 'Finance can only update job cards to invoiced status' });
      }
    }
    if (req.body?.mechanicId !== undefined && req.user.role !== 'owner') {
      return res.status(403).json({ error: 'Only garage owners can assign job cards' });
    }
    next();
  },
  requireTenantRecord('job_cards'),
  asyncHandler(async (req, res) => {
    logRequest(req, `update job card id=${req.params.id}`);
    const jobCard = await jobCardService.updateJobCard(Number(req.params.id), req.body);
    res.json(jobCard);
  })
);

app.get(
  '/api/v1/notifications',
  authenticateToken,
  asyncHandler(async (req, res) => {
    const userKey = `${req.user.role}:${req.user.id}`;
    const notifications = db
      .getAll('notifications')
      .filter((notification) => {
        if (req.user.role === 'customer') return notification.customerId === req.user.customerId;
        if (req.user.role === 'mechanic') return false;
        return notification.ownerId === getUserId(req);
      })
      .map((notification) => ({
        ...notification,
        read: (notification.readBy || []).includes(userKey),
      }))
      .sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt));
    res.json(notifications);
  })
);

app.put(
  '/api/v1/notifications/:id/read',
  authenticateToken,
  asyncHandler(async (req, res) => {
    if (req.user.role === 'mechanic') {
      return res.status(403).json({ error: 'Notification does not belong to you' });
    }
    const notification = db.getById('notifications', Number(req.params.id));
    if (!notification) return res.status(404).json({ error: 'Notification not found' });
    const canRead =
      req.user.role === 'customer'
        ? notification.customerId === req.user.customerId
        : notification.ownerId === getUserId(req);
    if (!canRead) return res.status(403).json({ error: 'Notification does not belong to you' });
    const userKey = `${req.user.role}:${req.user.id}`;
    const updated = await db.update('notifications', notification.id, {
      readBy: [...new Set([...(notification.readBy || []), userKey])],
    });
    res.json({ ...updated, read: true });
  })
);

app.delete(
  '/api/v1/job-cards/:id',
  authenticateToken,
  requireOwnerOrAdmin,
  requireTenantRecord('job_cards'),
  asyncHandler(async (req, res) => {
    logRequest(req, `delete job card id=${req.params.id}`);
    const result = await jobCardService.deleteJobCard(Number(req.params.id));
    res.json(result);
  })
);

app.get(
  '/api/v1/mechanics',
  authenticateToken,
  requireOwnerOrAdminOrMechanic,
  asyncHandler(async (req, res) => {
    logRequest(req, 'list mechanics');
    const userId = getUserId(req);
    const mechanics = await mechanicService.getAllMechanics(userId);
    res.json(mechanics);
  })
);

app.post(
  '/api/v1/mechanics',
  authenticateToken,
  requireOwnerOrAdmin,
  validate('mechanic'),
  asyncHandler(async (req, res) => {
    logRequest(req, `create mechanic name=${req.body?.name || 'missing'}`);
    const mechanic = await mechanicService.createMechanic(withTenant(req));
    res.json(mechanic);
  })
);

app.put(
  '/api/v1/mechanics/:id',
  authenticateToken,
  requireOwnerOrAdmin,
  requireTenantRecord('mechanics'),
  asyncHandler(async (req, res) => {
    logRequest(req, `update mechanic id=${req.params.id}`);
    const mechanic = await mechanicService.updateMechanic(Number(req.params.id), req.body);
    res.json(mechanic);
  })
);

app.delete(
  '/api/v1/mechanics/:id',
  authenticateToken,
  requireOwnerOrAdmin,
  requireTenantRecord('mechanics'),
  asyncHandler(async (req, res) => {
    logRequest(req, `delete mechanic id=${req.params.id}`);
    const result = await mechanicService.deleteMechanic(Number(req.params.id));
    res.json(result);
  })
);

app.get(
  '/api/v1/spare-parts',
  authenticateToken,
  requireRole('owner', 'admin', 'finance', 'inventory_manager'),
  asyncHandler(async (req, res) => {
    logRequest(req, 'list spare parts');
    const userId = getUserId(req);
    const spareParts = await inventoryService.getAllSpareParts(userId);
    res.json(spareParts);
  })
);

app.post(
  '/api/v1/spare-parts',
  authenticateToken,
  requireRole('owner', 'admin', 'finance', 'inventory_manager'),
  validate('sparePart'),
  asyncHandler(async (req, res) => {
    logRequest(req, `create spare part name=${req.body?.name || 'missing'}`);
    const sparePart = await inventoryService.createSparePart(withTenant(req));
    res.json(sparePart);
  })
);

app.put(
  '/api/v1/spare-parts/:id',
  authenticateToken,
  requireRole('owner', 'admin', 'finance', 'inventory_manager'),
  requireTenantRecord('spare_parts'),
  asyncHandler(async (req, res) => {
    logRequest(req, `update spare part id=${req.params.id}`);
    const sparePart = await inventoryService.updateSparePart(Number(req.params.id), req.body);
    res.json(sparePart);
  })
);

app.delete(
  '/api/v1/spare-parts/:id',
  authenticateToken,
  requireRole('owner', 'admin', 'finance', 'inventory_manager'),
  requireTenantRecord('spare_parts'),
  asyncHandler(async (req, res) => {
    logRequest(req, `delete spare part id=${req.params.id}`);
    const result = await inventoryService.deleteSparePart(Number(req.params.id));
    res.json(result);
  })
);

app.get(
  '/api/v1/invoices',
  authenticateToken,
  requireOwnerOrAdminOrFinance,
  asyncHandler(async (req, res) => {
    logRequest(req, 'list invoices');
    const userId = getUserId(req);
    const invoices = await billingService.getAllInvoices(userId);
    res.json(invoices);
  })
);

app.get(
  '/api/v1/company-profile',
  authenticateToken,
  requireOwnerOrAdmin,
  asyncHandler(async (req, res) => {
    const ownerId = getUserId(req);
    if (!ownerId) return res.status(403).json({ error: 'A garage owner account is required' });
    const profile = await companyProfileService.getByOwnerId(ownerId);
    res.json(profile);
  })
);

app.put(
  '/api/v1/company-profile',
  authenticateToken,
  requireRole('owner'),
  validate('companyProfile'),
  asyncHandler(async (req, res) => {
    const profile = await companyProfileService.save(Number(req.user.id), req.body);
    res.json(profile);
  })
);

app.post(
  '/api/v1/invoices',
  authenticateToken,
  requireOwnerOrAdminOrFinance,
  validate('invoice'),
  requireTenantReferences({ jobCardId: 'job_cards' }),
  asyncHandler(async (req, res) => {
    logRequest(req, `create invoice jobCardId=${req.body?.jobCardId || 'missing'}`);
    const invoice = await billingService.createInvoice(withTenant(req));
    res.json(invoice);
  })
);

app.put(
  '/api/v1/invoices/:id',
  authenticateToken,
  requireOwnerOrAdminOrFinance,
  requireTenantRecord('invoices'),
  asyncHandler(async (req, res) => {
    logRequest(req, `update invoice id=${req.params.id}`);
    const invoice = await billingService.updateInvoice(Number(req.params.id), req.body);
    res.json(invoice);
  })
);

app.post(
  '/api/v1/invoices/:id/print',
  authenticateToken,
  requireOwnerOrAdminOrFinance,
  requireTenantRecord('invoices'),
  asyncHandler(async (req, res) => {
    const result = await billingService.registerPrint(Number(req.params.id));
    res.json(result);
  })
);

app.post(
  '/api/v1/invoices/:id/payments',
  authenticateToken,
  requireOwnerOrAdminOrFinance,
  requireTenantRecord('invoices'),
  validate('payment'),
  asyncHandler(async (req, res) => {
    const result = await billingService.recordPayment(
      Number(req.params.id),
      req.body.amount,
      req.body.paymentMethod
    );
    res.json(result);
  })
);

app.post(
  '/api/v1/invoices/:id/receipts/:paymentId/print',
  authenticateToken,
  requireOwnerOrAdminOrFinance,
  requireTenantRecord('invoices'),
  asyncHandler(async (req, res) => {
    const result = await billingService.registerReceiptPrint(
      Number(req.params.id),
      req.params.paymentId
    );
    res.json(result);
  })
);

app.delete(
  '/api/v1/invoices/:id',
  authenticateToken,
  requireOwnerOrAdminOrFinance,
  requireTenantRecord('invoices'),
  asyncHandler(async (req, res) => {
    logRequest(req, `delete invoice id=${req.params.id}`);
    const result = await billingService.deleteInvoice(Number(req.params.id));
    res.json(result);
  })
);

app.get(
  '/api/v1/service-records',
  authenticateToken,
  requireOwnerOrAdminOrMechanic,
  asyncHandler(async (req, res) => {
    logRequest(req, 'list service records');
    const userId = getUserId(req);
    const serviceRecords = await serviceRecordService.getAllServiceRecords(userId);
    const visibleRecords =
      req.user.role === 'mechanic'
        ? serviceRecords.filter((record) => record.mechanicId === req.user.mechanicId)
        : serviceRecords;
    res.json(visibleRecords);
  })
);

app.post(
  '/api/v1/service-records',
  authenticateToken,
  requireOwnerOrAdminOrMechanic,
  validate('serviceRecord'),
  requireTenantReferences({ jobCardId: 'job_cards', mechanicId: 'mechanics' }),
  asyncHandler(async (req, res) => {
    logRequest(req, `create service record jobCardId=${req.body?.jobCardId || 'missing'}`);
    const serviceRecord = await serviceRecordService.createServiceRecord(withTenant(req));
    res.json(serviceRecord);
  })
);

app.delete(
  '/api/v1/service-records/:id',
  authenticateToken,
  requireOwnerOrAdmin,
  requireTenantRecord('service_records'),
  asyncHandler(async (req, res) => {
    logRequest(req, `delete service record id=${req.params.id}`);
    const result = await serviceRecordService.deleteServiceRecord(Number(req.params.id));
    res.json(result);
  })
);

app.get(
  '/api/v1/appointments',
  authenticateToken,
  requireOwnerOrAdminOrMechanic,
  asyncHandler(async (req, res) => {
    logRequest(req, 'list appointments');
    const userId = getUserId(req);
    const appointments = await appointmentService.getAllAppointments(userId);
    res.json(appointments);
  })
);

app.post(
  '/api/v1/appointments',
  authenticateToken,
  requireOwnerOrAdmin,
  validate('appointment'),
  requireTenantReferences({ customerId: 'customers', vehicleId: 'vehicles' }),
  asyncHandler(async (req, res) => {
    logRequest(req, `create appointment date=${req.body?.date || 'missing'}`);
    const appointment = await appointmentService.createAppointment(withTenant(req));
    res.json(appointment);
  })
);

app.put(
  '/api/v1/appointments/:id',
  authenticateToken,
  requireOwnerOrAdmin,
  requireTenantRecord('appointments'),
  asyncHandler(async (req, res) => {
    logRequest(req, `update appointment id=${req.params.id}`);
    const appointment = await appointmentService.updateAppointment(Number(req.params.id), req.body);
    res.json(appointment);
  })
);

app.delete(
  '/api/v1/appointments/:id',
  authenticateToken,
  requireOwnerOrAdmin,
  requireTenantRecord('appointments'),
  asyncHandler(async (req, res) => {
    logRequest(req, `delete appointment id=${req.params.id}`);
    const result = await appointmentService.deleteAppointment(Number(req.params.id));
    res.json(result);
  })
);

// ============================================
// Subscription Plans Routes
// ============================================

app.get(
  '/api/v1/subscription-plans',
  asyncHandler(async (req, res) => {
    const plans = await subscriptionPlanService.getAllPlans();
    res.json(plans);
  })
);

app.get(
  '/api/v1/subscription-plans/:id',
  asyncHandler(async (req, res) => {
    const plan = await subscriptionPlanService.getPlanById(Number(req.params.id));
    res.json(plan);
  })
);

app.post(
  '/api/v1/subscription-plans',
  authenticateToken,
  requireOwnerOrAdmin,
  asyncHandler(async (req, res) => {
    const plan = await subscriptionPlanService.createPlan(req.body);
    res.status(201).json(plan);
  })
);

app.put(
  '/api/v1/subscription-plans/:id',
  authenticateToken,
  requireOwnerOrAdmin,
  asyncHandler(async (req, res) => {
    const plan = await subscriptionPlanService.updatePlan(Number(req.params.id), req.body);
    res.json(plan);
  })
);

app.delete(
  '/api/v1/subscription-plans/:id',
  authenticateToken,
  requireOwnerOrAdmin,
  asyncHandler(async (req, res) => {
    await subscriptionPlanService.deletePlan(Number(req.params.id));
    res.json({ message: 'Subscription plan deleted' });
  })
);

// ============================================
// Registration Routes
// ============================================

app.post(
  '/api/v1/registrations',
  asyncHandler(async (req, res) => {
    const registration = await registrationService.createRegistration(req.body);
    res.status(201).json(registration);
  })
);

app.get(
  '/api/v1/registrations',
  authenticateToken,
  requireOwnerOrAdmin,
  asyncHandler(async (req, res) => {
    const registrations = await registrationService.getAllRegistrations();
    res.json(registrations);
  })
);

app.get(
  '/api/v1/registrations/stats',
  authenticateToken,
  requireOwnerOrAdmin,
  asyncHandler(async (req, res) => {
    const stats = await registrationService.getStats();
    res.json(stats);
  })
);

app.get(
  '/api/v1/registrations/:id',
  authenticateToken,
  requireOwnerOrAdmin,
  asyncHandler(async (req, res) => {
    const registration = await registrationService.getRegistrationById(Number(req.params.id));
    res.json(registration);
  })
);

app.put(
  '/api/v1/registrations/:id/status',
  authenticateToken,
  requireOwnerOrAdmin,
  asyncHandler(async (req, res) => {
    const { status, ...updates } = req.body;
    const registration = await registrationService.updateRegistrationStatus(
      Number(req.params.id),
      status,
      updates
    );
    await logAudit({
      actor: req.user,
      action: `registration.${status}`,
      targetType: 'registration',
      targetId: registration.id,
      details: { status, ...updates },
      ip: req.ip,
    });
    res.json(registration);
  })
);

app.post(
  '/api/v1/registrations/:id/approve-and-send',
  authenticateToken,
  requireOwnerOrAdmin,
  asyncHandler(async (req, res) => {
    const registration = await registrationService.updateRegistrationStatus(
      Number(req.params.id),
      'approved'
    );

    if (!registration.customerUserId) {
      throw new ValidationError('No customer account was created for this registration');
    }

    // Send the queued welcome email with credentials
    const emails = await emailService.getEmailOutbox();
    const pendingEmail = emails.find(
      (e) => e.to === registration.email && e.status === 'pending'
    );

    if (pendingEmail) {
      await emailService.sendEmail(pendingEmail.id);
    }

    await logAudit({
      actor: req.user,
      action: 'registration.approve_and_send',
      targetType: 'registration',
      targetId: registration.id,
      details: { customerUserId: registration.customerUserId },
      ip: req.ip,
    });

    res.json({ registration, emailSent: !!pendingEmail });
  })
);

app.post(
  '/api/v1/registrations/:id/verify',
  authenticateToken,
  requireOwnerOrAdmin,
  asyncHandler(async (req, res) => {
    const { result } = req.body;
    const registration = await registrationService.recordVerificationAttempt(
      Number(req.params.id),
      result
    );
    res.json(registration);
  })
);

app.post(
  '/api/v1/registrations/:id/verify-payment',
  authenticateToken,
  requireOwnerOrAdmin,
  asyncHandler(async (req, res) => {
    const registration = await registrationService.verifyPayment(Number(req.params.id));
    await logAudit({
      actor: req.user,
      action: 'registration.verify_payment',
      targetType: 'registration',
      targetId: registration.id,
      details: { paymentVerified: registration.paymentVerified, status: registration.status },
      ip: req.ip,
    });
    res.json(registration);
  })
);

app.put(
  '/api/v1/registrations/:id/plan',
  authenticateToken,
  requireOwnerOrAdmin,
  asyncHandler(async (req, res) => {
    const { planId } = req.body;
    if (!planId) {
      throw new ValidationError('planId is required');
    }
    const registration = await registrationService.changePlan(
      Number(req.params.id),
      planId
    );
    await logAudit({
      actor: req.user,
      action: 'registration.change_plan',
      targetType: 'registration',
      targetId: registration.id,
      details: { planId, previousPlanId: registration.previousPlanId },
      ip: req.ip,
    });
    res.json(registration);
  })
);

app.delete(
  '/api/v1/registrations/:id',
  authenticateToken,
  requireOwnerOrAdmin,
  asyncHandler(async (req, res) => {
    await registrationService.deleteRegistration(Number(req.params.id));
    res.json({ message: 'Registration deleted' });
  })
);

app.get(
  '/api/v1/email-outbox',
  authenticateToken,
  requireOwnerOrAdmin,
  asyncHandler(async (req, res) => {
    const emails = await emailService.getEmailOutbox();
    res.json(emails);
  })
);

app.post(
  '/api/v1/email-outbox/send-all',
  authenticateToken,
  requireOwnerOrAdmin,
  asyncHandler(async (req, res) => {
    const results = await emailService.sendAllPending();
    res.json({ results });
  })
);

app.post(
  '/api/v1/email-outbox/:id/send',
  authenticateToken,
  requireOwnerOrAdmin,
  asyncHandler(async (req, res) => {
    const email = await emailService.sendEmail(Number(req.params.id));
    res.json(email);
  })
);

app.post(
  '/api/v1/email-outbox/:id/retry',
  authenticateToken,
  requireOwnerOrAdmin,
  asyncHandler(async (req, res) => {
    const email = await emailService.retryFailed(Number(req.params.id));
    res.json(email);
  })
);

app.get(
  '/api/v1/audit-logs',
  authenticateToken,
  requireOwnerOrAdmin,
  asyncHandler(async (req, res) => {
    const logs = await getAuditLogs();
    res.json(logs);
  })
);

if (process.env.NODE_ENV === 'production') {
  const distExists = fs.existsSync(distPath);
  const indexExists = fs.existsSync(indexPath);
  console.log(`Dist directory exists: ${distExists}`);
  console.log(`Index.html exists: ${indexExists}`);

  if (distExists) {
    app.use(
      express.static(distPath, {
        setHeaders: (res, filePath) => {
          if (filePath.endsWith('index.html')) {
            res.setHeader('Cache-Control', 'no-store, no-cache, must-revalidate');
          } else if (filePath.includes(`${join('dist', 'assets')}`)) {
            res.setHeader('Cache-Control', 'public, max-age=31536000, immutable');
          }
        },
      })
    );
  }
  app.get('/', (req, res) => {
    logger.info('Serving index.html for root path');
    res.setHeader('Cache-Control', 'no-store, no-cache, must-revalidate');
    res.sendFile(indexPath);
  });
  app.get('/assets/*', (req, res) => {
    res
      .status(404)
      .json({ error: 'Static asset not found. Reload the page for the latest version.' });
  });
  app.get('/*', (req, res) => {
    console.log(`SPA fallback for: ${req.path}`);
    res.setHeader('Cache-Control', 'no-store, no-cache, must-revalidate');
    res.sendFile(indexPath);
  });
}

// Error handling middleware (must be last)
app.use(notFoundHandler);
app.use(errorHandler);

app.listen(PORT, () => {
  console.log(`Garage Management API running on http://localhost:${PORT}`);
});
