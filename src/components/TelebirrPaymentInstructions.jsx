import React, { useState, useCallback } from 'react';
import { Phone, Copy, CheckCircle2, AlertCircle, PhoneIcon as PhoneOutline } from 'lucide-react';

const TelebirrPaymentInstructions = ({ amount, onCopyNumber, onCopyAmount }) => {
  const [copied, setCopied] = useState(null); // 'number' | 'amount' | null

  const config = {
    recipientName: process.env.TELEBIRR_RECIPIENT_NAME || 'Garage Management Platform',
    recipientPhone: process.env.TELEBIRR_RECIPIENT_PHONE || '+251 9xx xxx xxx',
  };

  const handleCopy = (type, value) => {
    navigator.clipboard.writeText(value).then(() => {
      setCopied(type);
      setTimeout(() => setCopied(null), 2000);
      if (type === 'number') onCopyNumber?.();
      if (type === 'amount') onCopyAmount?.();
    });
  };

  return (
    <div className="bg-amber-50 border border-amber-200 rounded-2xl p-6 sm:p-8">
      <div className="flex items-start gap-3 mb-6">
        <div className="w-10 h-10 bg-amber-600 rounded-lg flex items-center justify-center text-white shrink-0">
          <Phone className="w-5 h-5" />
        </div>
        <div>
          <h3 className="text-lg font-bold text-amber-900">Pay via Telebirr</h3>
          <p className="text-sm text-amber-700 mt-1">
            Complete your subscription payment using the Telebirr mobile app
          </p>
        </div>
      </div>

      <div className="space-y-4">
        <div className="flex items-center justify-between p-3 bg-white rounded-lg border border-amber-100">
          <div>
            <p className="text-xs font-medium text-amber-600 uppercase tracking-wider">Recipient Name</p>
            <p className="text-sm font-medium text-gray-900">{config.recipientName}</p>
          </div>
          <button
            onClick={() => handleCopy('number', config.recipientName)}
            className="text-amber-600 hover:text-amber-700 text-xs font-medium flex items-center gap-1"
          >
            <Copy className={`w-3 h-3 ${copied === 'number' ? 'text-green-600' : ''}`} />
            {copied === 'number' ? 'Copied' : 'Copy'}
          </button>
        </div>

        <div className="flex items-center justify-between p-3 bg-white rounded-lg border border-amber-100">
          <div>
            <p className="text-xs font-medium text-amber-600 uppercase tracking-wider">Recipient Phone</p>
            <p className="text-sm font-medium text-gray-900 break-all">{config.recipientPhone}</p>
          </div>
          <button
            onClick={() => handleCopy('number', config.recipientPhone)}
            className="text-amber-600 hover:text-amber-700 text-xs font-medium flex items-center gap-1"
          >
            <Copy className={`w-3 h-3 ${copied === 'number' ? 'text-green-600' : ''}`} />
            {copied === 'number' ? 'Copied' : 'Copy'}
          </button>
        </div>

        <div className="flex items-center justify-between p-3 bg-white rounded-lg border border-amber-100">
          <div>
            <p className="text-xs font-medium text-amber-600 uppercase tracking-wider">Payment Amount</p>
            <p className="text-sm font-bold text-gray-900">{amount}</p>
          </div>
          <button
            onClick={() => handleCopy('amount', amount)}
            className="text-amber-600 hover:text-amber-700 text-xs font-medium flex items-center gap-1"
          >
            <Copy className={`w-3 h-3 ${copied === 'amount' ? 'text-green-600' : ''}`} />
            {copied === 'amount' ? 'Copied' : 'Copy'}
          </button>
        </div>

        <div className="bg-white rounded-xl p-5 border border-amber-100">
          <p className="text-xs font-medium text-amber-600 uppercase tracking-wider mb-3">Payment Steps</p>
          <ol className="space-y-3 text-sm text-gray-700 list-decimal list-inside">
            <li>
              Open the <strong>Telebirr app</strong> on your phone
            </li>
            <li>
              Select <strong>Pay Bill / Pay Merchant</strong>
            </li>
            <li>
              Enter recipient: <strong>{config.recipientPhone}</strong>
            </li>
            <li>
              Enter amount: <strong>{amount}</strong>
            </li>
            <li>
              Confirm the payment and save the receipt/SMS confirmation
            </li>
            <li>
              Return here and paste your receipt link or SMS confirmation
            </li>
          </ol>
        </div>

        <div className="bg-amber-100 rounded-lg p-4">
          <div className="flex items-start gap-2">
            <AlertCircle className="w-4 h-4 text-amber-600 shrink-0 mt-0.5" />
            <p className="text-sm text-amber-800">
              Keep your payment receipt safe. You will need to submit the receipt link or SMS confirmation for verification before your account can be activated.
            </p>
          </div>
        </div>
      </div>
    </div>
  );
};

export default TelebirrPaymentInstructions;
