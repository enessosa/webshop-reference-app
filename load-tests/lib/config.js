// Shared settings for all k6 scenarios.
export const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';

// Size of the seed data set (seed/…/SeedConfig.DEFAULT): product ids 1 … 10,000,
// customers customer-1 … customer-1000, 20 products per page.
export const PRODUCTS = 10000;
export const CUSTOMERS = 1000;
export const PAGE_SIZE = 20;

// Words that occur in the seeded product names and descriptions (seed/…/SeedGenerator).
export const SEARCH_TERMS = ['porcelain', 'glass', 'steel', 'oak', 'bamboo', 'cotton', 'linen', 'leather',
  'ceramic', 'copper', 'mug', 'lamp', 'chair', 'vase', 'blanket', 'basket', 'mirror', 'Classic', 'Nordic',
  'Vintage'];

// Reads a number from -e NAME=…, with a default.
export function numberEnv(name, fallback) {
  const value = __ENV[name];
  if (value === undefined || value === '') {
    return fallback;
  }
  const number = Number(value);
  if (Number.isNaN(number)) {
    throw new Error(`${name} must be a number, got "${value}"`);
  }
  return number;
}

export function stringEnv(name, fallback) {
  const value = __ENV[name];
  return value === undefined || value === '' ? fallback : value;
}
