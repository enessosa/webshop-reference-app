// S4 – sporadic traffic over a simulated day (Study 01 cost; Study 02 traffic profiles):
// a few requests per hour with idle periods, so a scale-to-zero platform scales down in between.
// The times are random but reproducible (SEED), so every variant gets exactly the same day.
//
//   load-tests/run.sh sporadic -e REQUESTS_PER_DAY=72 -e PROFILE=even
//   load-tests/run.sh sporadic -e TIME_SCALE=60          # test run: one hour lasts one minute
//
// REQUESTS_PER_DAY  total requests of the day (default 72, i.e. 3 per hour on average)
// PROFILE           even (all hours alike) or office (only 08–18 h, peaks at 10 and 14 h)
// HOURS             length of the simulated period (default 24)
// SEED              seed of the random times (default 1)
// TIME_SCALE        speed-up factor, 1 = real time
import { sleep } from 'k6';
import { numberEnv, stringEnv } from '../lib/config.js';
import { reportPerRequest } from '../lib/summary.js';
import { userAction } from '../lib/workload.js';

const REQUESTS_PER_DAY = numberEnv('REQUESTS_PER_DAY', 72);
const PROFILE = stringEnv('PROFILE', 'even');
const HOURS = numberEnv('HOURS', 24);
const SEED = numberEnv('SEED', 1);
const TIME_SCALE = numberEnv('TIME_SCALE', 1);

const PROFILES = {
  even: Array(24).fill(1),
  //       0  1  2  3  4  5  6  7  8  9 10 11 12 13 14 15 16 17 18 19 20 21 22 23
  office: [0, 0, 0, 0, 0, 0, 0, 0, 2, 3, 4, 3, 2, 3, 4, 3, 2, 1, 0, 0, 0, 0, 0, 0],
};
if (!PROFILES[PROFILE]) {
  throw new Error(`PROFILE must be one of ${Object.keys(PROFILES).join(', ')}`);
}

// small deterministic random generator (mulberry32); Math.random cannot be seeded in k6
function random(seed) {
  let state = seed >>> 0;
  return () => {
    state = (state + 0x6d2b79f5) >>> 0;
    let t = state;
    t = Math.imul(t ^ (t >>> 15), t | 1);
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

// seconds since the start of the run at which a request is sent
function schedule() {
  const next = random(SEED);
  const weights = PROFILES[PROFILE];
  const total = weights.reduce((a, b) => a + b, 0);
  const times = [];
  for (let hour = 0; hour < HOURS; hour++) {
    const weight = weights[hour % 24];
    const count = Math.round((REQUESTS_PER_DAY * weight) / total);
    for (let i = 0; i < count; i++) {
      times.push(hour * 3600 + next() * 3600);
    }
  }
  return times.sort((a, b) => a - b);
}

const TIMES = schedule();

export const options = {
  scenarios: {
    day: {
      executor: 'per-vu-iterations',
      vus: 1,
      iterations: 1,
      maxDuration: `${Math.ceil((HOURS * 3600) / TIME_SCALE) + 600}s`,
    },
  },
  thresholds: reportPerRequest('day'),
};

// sleeps until the given second of the simulated day; measured from the start, so slow
// responses (e.g. cold starts) do not shift the following requests
function waitUntil(start, second) {
  const wait = start + (second * 1000) / TIME_SCALE - Date.now();
  if (wait > 0) {
    sleep(wait / 1000);
  }
}

export default function () {
  const start = Date.now();
  for (const at of TIMES) {
    waitUntil(start, at);
    userAction();
  }
  waitUntil(start, HOURS * 3600);   // the day ends idle, as it would in reality
}
