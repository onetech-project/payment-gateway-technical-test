#!/usr/bin/env node
/**
 * Computes the simulated SNAP HMAC-SHA256 signature for a Manjo Payment Gateway request
 * and prints a ready-to-run curl command.
 *
 * Recipe (must match SignatureService.java):
 *   stringToSign = METHOD + ":" + relativeUrl + ":" +
 *                  lowerHex(SHA-256(minify(body))) + ":" + timestamp
 *   X-SIGNATURE  = base64( HMAC-SHA256(stringToSign, clientSecret) )
 *
 * Usage:
 *   node tools/sign.mjs <METHOD> <relativeUrl> '<jsonBody>' [secret] [baseUrl]
 *
 * Example:
 *   node tools/sign.mjs POST /api/v1/qr/generate \
 *     '{"partnerReferenceNo":"DIRECT-API-NMS-demo1","merchantId":"EP27842182","amount":{"value":"10000.00","currency":"IDR"}}'
 */
import crypto from 'node:crypto';

const [, , method = 'POST', relativeUrl = '/api/v1/qr/generate', rawBody = '{}'] = process.argv;
const secret = process.argv[6] || process.env.MANJO_CLIENT_SECRET || 'manjo-super-secret-key';
const baseUrl = process.argv[7] || process.env.MANJO_BASE_URL || 'http://localhost:8080';

// Canonicalise (minify) the JSON body so whitespace doesn't change the hash.
let minified;
try {
  minified = JSON.stringify(JSON.parse(rawBody));
} catch {
  minified = rawBody;
}

const timestamp = new Date().toISOString();
const bodyHash = crypto.createHash('sha256').update(minified, 'utf8').digest('hex');
const stringToSign = `${method.toUpperCase()}:${relativeUrl}:${bodyHash}:${timestamp}`;
const signature = crypto.createHmac('sha256', secret).update(stringToSign, 'utf8').digest('base64');

console.log('# X-TIMESTAMP:', timestamp);
console.log('# X-SIGNATURE:', signature);
console.log('# stringToSign:', stringToSign);
console.log();
console.log(
  [
    `curl -i -X ${method.toUpperCase()} '${baseUrl}${relativeUrl}'`,
    `  -H 'Content-Type: application/json'`,
    `  -H 'X-TIMESTAMP: ${timestamp}'`,
    `  -H 'X-SIGNATURE: ${signature}'`,
    `  -d '${minified}'`,
  ].join(' \\\n'),
);
