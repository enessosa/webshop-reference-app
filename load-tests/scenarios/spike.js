// S3 – spike (Study 01): the load jumps at once to FACTOR × RATE. For "from scale-to-zero", start
// it when the platform has scaled the app to zero replicas (checked outside k6, e.g. by the study).
//
//   load-tests/run.sh spike -e RATE=20 -e FACTOR=10 -e DURATION=3m
//
// RATE      base rate of S2 in requests per second; FACTOR multiplies it (default 10)
// DURATION  length of the spike (default 3m)
import { numberEnv, stringEnv } from '../lib/config.js';
import { reportPerRequest } from '../lib/summary.js';
import { userAction } from '../lib/workload.js';

const RATE = numberEnv('RATE', 10) * numberEnv('FACTOR', 10);
const DURATION = stringEnv('DURATION', '3m');
const MAX_VUS = numberEnv('MAX_VUS', 2000);

export const options = {
  scenarios: {
    spike: {
      executor: 'constant-arrival-rate',
      rate: RATE,
      timeUnit: '1s',
      duration: DURATION,
      preAllocatedVUs: Math.min(MAX_VUS, RATE),
      maxVUs: MAX_VUS,
    },
  },
  thresholds: reportPerRequest('spike'),
};

export default function () {
  userAction();
}
