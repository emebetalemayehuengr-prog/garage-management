import React, { useState, useCallback } from 'react';
import { Copy, Clipboard, FileText, Clock, AlertCircle, CheckCircle2 } from 'lucide-react';

const ReceiptParser = ({ onReceiptParsed, initialValue = '' }) => {
  const [value, setValue] = useState(initialValue);
  const [parsed, setParsed] = useState(null);
  const [parsing, setParsing] = useState(false);
  const [error, setError] = useState(null);

  const parseReceipt = useCallback((input) => {
    setParsing(true);
    setError(null);

    // Simulate parsing delay for UX
    setTimeout(() => {
      const result = parseTelebirrInput(input);
      if (result.error) {
        setError(result.error);
        setParsed(null);
      } else {
        setParsed(result);
        onReceiptParsed?.(result);
      }
      setParsing(false);
    }, 600);
  }, [onReceiptParsed]);

  const handlePaste = async () => {
    try {
      const clipboardText = await navigator.clipboard.readText();
      setValue(clipboardText);
      parseReceipt(clipboardText);
    } catch {
      setError('Unable to read clipboard. Please paste manually.');
    }
  };

  const handleChange = (e) => {
    setValue(e.target.value);
    setError(null);
    setParsed(null);
    if (e.target.value.trim()) {
      parseReceipt(e.target.value);
    }
  };

  if (!value.trim()) {
    return (
      <div className="bg-white border border-gray-200 rounded-xl p-6">
        <div className="flex items-center gap-3 mb-4">
          <Clipboard className="w-5 h-5 text-blue-600" />
          <h3 className="text-sm font-bold text-gray-900">Receipt Evidence</h3>
        </div>
        <p className="text-sm text-gray-600 mb-4">
          Paste your Telebirr receipt URL or SMS confirmation here for verification.
        </p>
        <textarea
          value={value}
          onChange={handleChange}
          rows={4}
          className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent outline-none"
          placeholder="https://transactioninfo.ethiotelecom.et/receipt/XXXX or SMS confirmation message..."
        />
        <div className="flex gap-2 mt-3">
          <button
            onClick={handlePaste}
            className="flex-1 px-4 py-2 bg-gray-100 text-gray-700 text-sm font-medium rounded-lg hover:bg-gray-200 transition flex items-center justify-center gap-2"
          >
            <Clipboard className="w-4 h-4" />
            Paste from clipboard
          </button>
        </div>
      </div>
    );
  }

  return (
    <div className="bg-white border border-gray-200 rounded-xl p-6">
      <div className="flex items-center gap-3 mb-4">
        <FileText className="w-5 h-5 text-blue-600" />
        <h3 className="text-sm font-bold text-gray-900">Parsed Receipt Details</h3>
      </div>

      {parsing ? (
        <div className="flex items-center justify-center py-4">
          <Clock className="w-5 h-5 animate-spin text-blue-600" />
          <span className="ml-2 text-sm text-gray-600">Verifying receipt...</span>
        </div>
      ) : error ? (
        <div className="p-3 bg-red-50 border border-red-200 rounded-lg flex items-start gap-2">
          <AlertCircle className="w-4 h-4 text-red-500 shrink-0 mt-0.5" />
          <span className="text-sm text-red-700">{error}</span>
        </div>
      ) : parsed && (
        <>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 mb-4">
            <div className="bg-gray-50 p-3 rounded-lg">
              <p className="text-xs font-medium text-gray-500 uppercase">Transaction Reference</p>
              <p className="text-sm font-medium text-gray-900 break-all">{parsed.transactionReference}</p>
            </div>
            <div className="bg-gray-50 p-3 rounded-lg">
              <p className="text-xs font-medium text-gray-500 uppercase">Amount</p>
              <p className="text-sm font-medium text-gray-900">{parsed.amount}</p>
            </div>
            <div className="bg-gray-50 p-3 rounded-lg">
              <p className="text-xs font-medium text-gray-500 uppercase">Recipient</p>
              <p className="text-sm font-medium text-gray-900 break-all">{parsed.recipientName}</p>
            </div>
            <div className="bg-gray-50 p-3 rounded-lg">
              <p className="text-xs font-medium text-gray-500 uppercase">Phone</p>
              <p className="text-sm font-medium text-gray-900 break-all">{parsed.recipientPhone}</p>
            </div>
            <div className="bg-gray-50 p-3 rounded-lg">
              <p className="text-xs font-medium text-gray-500 uppercase">Date & Time</p>
              <p className="text-sm font-medium text-gray-900">{parsed.transactionDate}</p>
            </div>
            <div className="bg-gray-50 p-3 rounded-lg">
              <p className="text-xs font-medium text-gray-500 uppercase">Status</p>
              <span className={`text-xs font-medium ${parsed.status === 'success' ? 'text-green-600 bg-green-50' : 'text-amber-600 bg-amber-50'}`} px-2 py-1 rounded>
                {parsed.status}
              </span>
            </div>
          </div>

          {parsed.receiptUrl && (
            <div className="mb-4">
              <p className="text-xs font-medium text-gray-500 uppercase mb-1">Official Receipt URL</p>
              <a
                href={parsed.receiptUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="text-sm text-blue-600 hover:underline break-all"
              >
                {parsed.receiptUrl}
              </a>
            </div>
          )}

          <div className="bg-amber-50 rounded-lg p-3">
            <div className="flex items-start gap-2">
              <AlertCircle className="w-4 h-4 text-amber-600 shrink-0 mt-0.5" />
              <p className="text-sm text-amber-800">
                This information is extracted from your SMS/receipt and is treated as preliminary. Our team will verify it against the official Ethio Telecom receipt service before approving your application.
              </p>
            </div>
          </div>
        </>
      )}
    </div>
  );
};

// Parse Telebirr SMS or receipt URL
function parseTelebirrInput(input) {
  // Try to extract transaction ID from receipt URL
  const urlMatch = input.match(/transactioninfo\.ethiotelecom\.et\/receipt\/([A-Za-z0-9]+)/);
  if (urlMatch) {
    return {
      transactionReference: urlMatch[1],
      receiptUrl: `https://transactioninfo.ethiotelecom.et/receipt/${urlMatch[1]}`,
      amount: null,
      recipientName: null,
      recipientPhone: null,
      transactionDate: null,
      status: 'pending',
      source: 'url',
    };
  }

  // Try to parse SMS format
  // Common Telebirr SMS: "You have received Birr 500.00 from XXX (09xxxxxxxx) on 2026-01-15 10:30:00. Ref: XXXXXXXX"
  const smsPatterns = [
    // Amount
    /(?:Birr|ETB)\s*([\d,]+\.?\d*)/i,
    // Reference
    /(?:Ref|Reference|TXN|Transaction)[:\s]*([A-Za-z0-9]{6,})/i,
    // Phone
    /(\+?251\s?\d{9}|\d{10})/,
    // Date
    /(\d{4}-\d{2}-\d{2}[\sT]\d{2}:\d{2}:\d{2})/,
    // Recipient name
    /from\s+([A-Za-z\s]+?)\s*\(/i,
  ];

  const amountMatch = input.match(smsPatterns[0]);
  const refMatch = input.match(smsPatterns[1]);
  const phoneMatch = input.match(smsPatterns[2]);
  const dateMatch = input.match(smsPatterns[3]);
  const nameMatch = input.match(smsPatterns[4]);

  if (!refMatch && !amountMatch) {
    return {
      error: 'Unable to parse receipt. Please ensure you pasted a valid Telebirr receipt URL or SMS confirmation.',
    };
  }

  return {
    transactionReference: refMatch ? refMatch[1] : 'UNKNOWN',
    receiptUrl: null,
    amount: amountMatch ? amountMatch[1] : null,
    recipientName: nameMatch ? nameMatch[1].trim() : null,
    recipientPhone: phoneMatch ? phoneMatch[1] : null,
    transactionDate: dateMatch ? dateMatch[1] : null,
    status: 'pending',
    source: 'sms',
  };
}

export default ReceiptParser;
