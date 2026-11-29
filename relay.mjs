import net from 'node:net';
import tls from 'node:tls';
import fs from 'node:fs';
import { timingSafeEqual } from 'node:crypto';

const { RELAY_TOKEN, TLS_CERT, TLS_KEY, GUEST_IP, HOST_PORT = 7443, GAME_PORT = 7777 } = process.env;
if (!/^[a-f0-9]{64}$/.test(RELAY_TOKEN ?? '') || !TLS_CERT || !TLS_KEY || !net.isIP(GUEST_IP ?? '')) {
  throw new Error('Set TLS_CERT, TLS_KEY, GUEST_IP and RELAY_TOKEN (64 lowercase hex characters).');
}

let waitingHost;
let active = false;
const hosts = tls.createServer({
  cert: fs.readFileSync(TLS_CERT),
  key: fs.readFileSync(TLS_KEY),
  minVersion: 'TLSv1.2'
}, host => {
  host.on('error', () => host.destroy());
  host.on('close', () => {
    if (waitingHost === host) waitingHost = undefined;
  });
  host.setTimeout(10000, () => host.destroy());
  let token = Buffer.alloc(0);
  function authenticate(chunk) {
    if (token.length + chunk.length > 65) return host.destroy();
    token = Buffer.concat([token, chunk]);
    if (token.length < 65) return;
    if (token[64] !== 10 || !timingSafeEqual(token.subarray(0, 64), Buffer.from(RELAY_TOKEN))
        || active || waitingHost) return host.destroy();
    host.removeListener('data', authenticate);
    host.pause();
    host.setTimeout(0);
    host.setKeepAlive(true, 30000);
    waitingHost = host;
  }
  host.on('data', authenticate);
});

const guests = net.createServer(guest => {
  guest.on('error', () => guest.destroy());
  const ip = guest.remoteAddress?.replace(/^::ffff:/, '');
  if (ip !== GUEST_IP || active || !waitingHost) return guest.destroy();
  const host = waitingHost;
  waitingHost = undefined;
  active = true;
  function disconnect() {
    host.destroy();
    guest.destroy();
  }
  host.once('close', () => {
    active = false;
    disconnect();
  });
  guest.once('close', disconnect);
  host.write(Buffer.from([1]));
  guest.pipe(host);
  host.pipe(guest);
});

hosts.listen(Number(HOST_PORT), () => console.log('Android tunnel ready'));
guests.listen(Number(GAME_PORT), () => console.log('Terraria TCP ready'));
