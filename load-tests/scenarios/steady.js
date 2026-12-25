// S2 – steady load (Study 01; also Study 03 H2): ramp-up, then constant load with the user mix of
// lib/workload.js (85 % reads, 15 % checkouts). The ramp-up is the warm-up: its requests are tagged
// scenario=warmup and must be discarded; only scenario=measure is evaluated.
//
//   load-tests/run.sh steady -e RATE=20 -e RAMP=5m -e DURATION=15m
//
// RATE      requests per second during the measurement (to be fixed per study)
// RAMP      length of the ramp-up / warm-up (default 5m, Study 01)
// DURATION  length of the measurement (default 15m, Study 01)
// MAX_VUS   upper limit of virtual users; dropped_iterations > 0 means the app could not keep up
import { numberEnv, stringEnv } from '../lib/config.js';
import { reportPerRequest } from '../lib/summary.js';
import { userAction } from '../lib/workload.js';

const RATE = numberEnv('RATE', 10);
const RAMP = stringEnv('RAMP', '5m');
const DURATION = stringEnv('DURATION', '15m');
const MAX_VUS = numberEnv('MAX_VUS', 500);

export const options = {
  scenarios: {
    warmup: {
      executor: 'ramping-arrival-rate',
      startRate: 0,
      timeUnit: '1s',
      stages: [{ duration: RAMP, target: RATE }],
      preAllocatedVUs: Math.min(MAX_VUS, Math.max(10, RATE)),
      maxVUs: MAX_VUS,
    },
    measure: {
      executor: 'constant-arrival-rate',
      rate: RATE,
      timeUnit: '1s',
      duration: DURATION,
      startTime: RAMP,
      preAllocatedVUs: Math.min(MAX_VUS, Math.max(10, RATE)),
      maxVUs: MAX_VUS,
    },
  },
  thresholds: reportPerRequest('measure'),
};

export default function () {
  userAction();
}
