import http from 'node:http';
import { performance } from 'node:perf_hooks';
import { writeFileSync } from 'node:fs';

// Local read-only, closed-loop benchmark. No login, booking writes or external calls.
const base = new URL(process.env.LOAD_BASE || 'http://127.0.0.1:8080');
if (!['127.0.0.1', 'localhost'].includes(base.hostname) || base.protocol !== 'http:') throw new Error('Local HTTP only');
const prefix = process.env.LOAD_PREFIX || '/api';
const seconds = Number(process.env.LOAD_SECONDS || 20);
const levels = (process.env.LOAD_LEVELS || '1,5,10,20,40,80').split(',').map(Number);
if (!(seconds > 0 && seconds <= 60) || levels.some(n => !Number.isInteger(n) || n < 1 || n > 100)) throw new Error('Unsafe load parameters');
const agent = new http.Agent({ keepAlive: true, maxSockets: 100 });
const paths = [
  `${prefix}/availability/search?checkIn=2026-11-10&checkOut=2026-11-12&guests=2&rooms=1`,
  `${prefix}/hotels`,
];
function request(path) {
  return new Promise(resolve => {
    const start = performance.now(); let done = false;
    const finish = (ok, status, count = 0) => { if (!done) { done = true; resolve({ ms: performance.now() - start, ok, status, count }); } };
    const req = http.get(new URL(path, base), { agent }, res => {
      let body = ''; res.setEncoding('utf8'); res.on('data', chunk => body += chunk);
      res.on('end', () => { try { const data = JSON.parse(body); finish(res.statusCode === 200 && Array.isArray(data) && data.length > 0, res.statusCode, data.length); } catch { finish(false, res.statusCode); } });
      res.on('error', () => finish(false, 'response_error'));
    });
    const timer = setTimeout(() => req.destroy(new Error('deadline')), 5000);
    req.on('close', () => clearTimeout(timer));
    req.on('error', () => finish(false, 'network_or_timeout'));
  });
}
const report = { startedAt: new Date().toISOString(), base: base.href, paths, node: process.version, model: 'closed-loop, no think time, 80% search / 20% hotels', durationSeconds: seconds, thresholds: { p95Ms: 1000, errorRate: 0.01 }, stages: [] };
try {
  for (const path of paths) { const probe = await request(path); if (!probe.ok) throw new Error(`Preflight failed ${path}: ${JSON.stringify(probe)}`); console.log('preflight', path, probe.count); }
  const warmEnd = performance.now() + 10000;
  while (performance.now() < warmEnd) await request(paths[0]);
  for (const concurrency of levels) {
    const values = [], statuses = {}, perPath = [[], []]; let errors = 0, sequence = 0;
    const cpuStart = process.cpuUsage(), start = performance.now(), deadline = start + seconds * 1000;
    await Promise.all(Array.from({ length: concurrency }, async () => {
      while (performance.now() < deadline) {
        const idx = sequence++ % 5 === 0 ? 1 : 0;
        const result = await request(paths[idx]); values.push(result.ms); perPath[idx].push(result.ms);
        statuses[result.status] = (statuses[result.status] || 0) + 1;
        if (!result.ok) errors++;
      }
    }));
    const elapsed = (performance.now() - start) / 1000;
    const stats = arr => { arr.sort((a,b)=>a-b); const p=q=>Number(arr[Math.max(0, Math.ceil(arr.length*q)-1)]?.toFixed(2)); return { n: arr.length, p50: p(.5), p95: p(.95), p99: p(.99), max: p(1) }; };
    const cpu=process.cpuUsage(cpuStart);
    const stage = { concurrency, elapsedSeconds: +elapsed.toFixed(2), requests: values.length, rps: +(values.length/elapsed).toFixed(2), errors, errorRate: errors/values.length, latencyMs: stats(values), byPath: perPath.map(stats), statuses, generatorCpuOneCorePercent: +((cpu.user+cpu.system)/1e6/elapsed*100).toFixed(1) };
    stage.pass = stage.errorRate < .01 && stage.latencyMs.p95 < 1000;
    report.stages.push(stage); console.log(JSON.stringify(stage));
    if (!stage.pass) { report.stopReason = 'First stage exceeding provisional threshold'; break; }
    await new Promise(r => setTimeout(r, 2000));
  }
  report.completedAt = new Date().toISOString();
} finally {
  agent.destroy(); writeFileSync(process.env.LOAD_OUTPUT || 'performance-results.json', JSON.stringify(report, null, 2));
}
