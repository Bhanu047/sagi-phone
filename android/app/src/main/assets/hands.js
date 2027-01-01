'use strict';
// The work laptop: this phone is its Bluetooth keyboard and mouse, so nothing is installed there. A keyboard can press, not read:
// Sagi knows nothing about that computer, and every key goes there only because it was tapped here.
const Hands = (() => {
  const C = 1, H = 2, A = 4, G = 8, L = c => 4 + c.charCodeAt(0) - 97, watch1 = new Set(); let state = 'off', name = '', change = null, autoOff = false;
  const tell = k => { const s = k || state; change?.(s); for (const f of watch1) { try { f(s); } catch { } } };
  // Keys by name: Windows, and what differs on a Mac.
  const WIN = { copy: [C, L('c')], paste: [C, L('v')], cut: [C, L('x')], undo: [C, L('z')], redo: [C, L('y')], save: [C, L('s')], find: [C, L('f')], all: [C, L('a')], print: [C, L('p')], new: [C, L('n')], bold: [C, L('b')], bigger: [C, 46], smaller: [C, 45], newtab: [C, L('t')], closetab: [C, L('w')], reopen: [C | H, L('t')], nexttab: [C, 43], back: [A, 80], forward: [A, 79], reload: [C, L('r')], show: [0, 62], right: [0, 79], left: [0, 80], black: [0, L('b')], escape: [0, 41], slide: [C, L('m')], filter: [C | H, L('l')], sum: [A, 46], today: [C, 51], gofile: [C, L('p')], commands: [C | H, L('p')], findall: [C | H, L('f')], terminal: [C, 53], comment: [C, 56], format: [H | A, L('f')], reply: [C, L('r')], replyall: [C | H, L('r')], desktop: [G, L('d')], halfleft: [G, 80], halfright: [G, 79], windows: [G, 43], emoji: [G, 55], clipboard: [G, L('v')], enter: [0, 40], tab: [0, 43], backspace: [0, 42], lock: [G, L('l')], shot: [G | H, L('s')], run: [G, L('r')], space: [0, 44], up: [0, 82], down: [0, 81], home: [0, 74], end: [0, 77], page_up: [0, 75], page_down: [0, 78], pageup: [0, 75], pagedown: [0, 78], pgup: [0, 75], pgdn: [0, 78], delete: [0, 76], del: [0, 76], insert: [0, 73], switchapp: [A, 43], f1: [0, 58], f2: [0, 59], f3: [0, 60], f4: [0, 61], f5: [0, 62], f6: [0, 63], f7: [0, 64], f8: [0, 65], f9: [0, 66], f10: [0, 67], f11: [0, 68], f12: [0, 69] };
  const MAC = { switchapp: [G, 43], redo: [G | H, L('z')], back: [G, 47], forward: [G, 48], nexttab: [C, 43], show: [G | H, 40], sum: [G | H, L('t')], format: [H | A, L('f')], terminal: [C, 53], desktop: [G, 60 + 8], halfleft: [C | 0, 80], halfright: [C, 79], windows: [C, 82], emoji: [C | G, 44], clipboard: null, lock: [C | G, L('q')], shot: [G | H, 34], today: [C, 51], slide: [G | H, L('n')], filter: [G | H, L('f')], run: null };
  const CALL = { Teams: { mic: [C | H, L('m')], camera: [C | H, L('o')], hand: [C | H, L('k')], share: [C | H, L('e')], leave: [C | H, L('h')] }, Zoom: { mic: [A, L('a')], camera: [A, L('v')], hand: [A, L('y')], share: [A, L('s')], leave: [A, L('q')] }, Meet: { mic: [C, L('d')], camera: [C, L('e')], hand: [C | A, L('h')], share: null, leave: null } }, ZOOMMAC = { mic: [G | H, L('a')], camera: [G | H, L('v')], hand: [A, L('y')], share: [G | H, L('s')], leave: [G, L('w')] };
  const mac = () => !!S.set.mac, cmd = k => k && [k[0] & C ? k[0] & ~C | G : k[0], k[1]], key = n => mac() ? n in MAC ? MAC[n] : cmd(WIN[n]) : WIN[n], app = () => CALL[S.set.call] ? S.set.call : 'Teams';
  // A key name, or a shortcut such as ctrl+shift+t or alt+tab.
  function combo(n) {
    const w = String(n || '').trim().toLowerCase(), p = w.split('+').map(x => x.trim()).filter(Boolean); if (!p.length) return null;
    if (p.length === 1) return key(p[0]) || (/^[a-z]$/.test(p[0]) ? [0, L(p[0])] : /^[0-9]$/.test(p[0]) ? [0, 30 + +p[0]] : null);
    const b = p.pop(); let k = key(b) || (/^[a-z]$/.test(b) ? [0, L(b)] : /^[0-9]$/.test(b) ? [0, 30 + +b] : null); if (!k) return null; let m = k[0];
    for (const x of p) { if (x === 'ctrl' || x === 'control') m |= C; else if (x === 'shift') m |= H; else if (x === 'alt' || x === 'option') m |= A; else if (x === 'win' || x === 'cmd' || x === 'command' || x === 'super') m |= G; else return null; }
    return [m, k[1]];
  }
  // How long the steps take, so that the next job waits for this one.
  const long = l => l.reduce((s, x) => s + (x[0] === 'w' ? x[1] : x[0] === 't' ? x[1].length * 62 : 60), 60), send = async l => { if (state !== 'on') throw Error('The computer is not connected.'); if (!N.press(JSON.stringify(l))) throw Error('The computer is not connected.'); await new Promise(r => setTimeout(r, long(l))); }, K = k => ['k', k[0], k[1]];
  const SOUND = { mute: 0xE2, up: 0xE9, down: 0xEA, play: 0xCD, next: 0xB5, prev: 0xB6, bright: 0x6F, dim: 0x70 }, many = (n, c) => Array.from({ length: n }, () => ['c', c]);
  const open = t => mac() ? [['k', G, 44], ['w', 500], ['t', t], ['w', 700], ['k', 0, 40], ['w', 900]] : [['k', G, 0], ['w', 700], ['t', t], ['w', 1100], ['k', 0, 40], ['w', 900]];
  // A sentence on a key becomes keys. What a keyboard cannot do gives null.
  function plan(s) {
    const t = s.trim().replace(/[.!]+$/, ''), l = t.toLowerCase(); let m;
    if (m = /^type\s+([\s\S]+)$/i.exec(s.trim())) return [[['t', m[1]]], 'Typed.'];
    if (m = /^(?:open|start|launch)\s+(?:the |my )?(.+?)(?: app)?$/i.exec(t)) { const x = m[1]; if (/^(?:https?:\/\/)?[\w-]+(?:\.[\w-]+)+(?:\/\S*)?$/.test(x)) { const u = /^https?:/.test(x) ? x : 'https://' + x; return mac() ? [open(u), 'Opened ' + x + '.'] : [[K(WIN.run), ['w', 600], ['t', u], ['w', 200], ['k', 0, 40], ['w', 900]], 'Opened ' + x + '.']; } return [open(x), 'Opened ' + x + '.']; }
    if (/^lock\b/.test(l)) return [[K(key('lock'))], 'Locked.']; if (/^(?:take a )?screenshot$/.test(l)) return [[K(key('shot'))], 'Choose the part of the screen.'];
    if (m = /volume (?:to|at) (\d{1,3})/.exec(l)) return [[...many(50, SOUND.down), ...many(Math.round(Math.min(100, m[1]) / (mac() ? 6.25 : 2)), SOUND.up)], 'The volume is at about ' + Math.min(100, m[1]) + '%.'];
    if (/^(?:un)?mute(?: the (?:sound|computer|laptop))?$/.test(l)) return [many(1, SOUND.mute), 'Sound off or on.']; if (/^turn it up$|louder|volume up/.test(l)) return [many(3, SOUND.up), 'Louder.']; if (/^turn it down$|softer|volume down/.test(l)) return [many(3, SOUND.down), 'Softer.'];
    if (/^(?:play|pause)(?: or pause)?(?: the)?(?: music| song)?$/.test(l)) return [many(1, SOUND.play), 'Play or pause.']; if (/^next song$/.test(l)) return [many(1, SOUND.next), 'Next one.']; if (/^previous song$/.test(l)) return [many(1, SOUND.prev), 'The one before.'];
    if (/brightness (?:up|down)/.test(l)) return /up/.test(l) ? [many(2, SOUND.bright), 'Brighter.'] : [many(2, SOUND.dim), 'Dimmer.'];
    const c = /^switch the mic$/.test(l) ? 'mic' : /^switch the camera$/.test(l) ? 'camera' : /^raise my hand$/.test(l) ? 'hand' : /^share my screen$/.test(l) ? 'share' : /^leave the meeting$/.test(l) ? 'leave' : ''; if (c) { const k = app() === 'Zoom' ? mac() ? ZOOMMAC[c] : CALL.Zoom[c] : mac() ? cmd(CALL[app()][c]) : CALL[app()][c]; return k ? [[K(k)], { mic: 'Mic switched.', camera: 'Camera switched.', hand: 'Hand switched.', share: 'Choose what to share.', leave: 'Left the meeting.' }[c] + ' The call must be in front.'] : [null, app() + ' has no key for that. Use the trackpad.']; }
    if (m = /^(?:press )?(copy|paste|cut|undo|redo|save|find|print|enter|tab|escape|backspace|space|delete|del|insert|home|end|page ?up|page ?down|up|down|left|right|switchapp)$/.exec(l)) { const n = m[1] === 'del' ? 'delete' : /^page ?up$/.test(m[1]) ? 'page_up' : /^page ?down$/.test(m[1]) ? 'page_down' : m[1]; const k = combo(n); return k ? [[K(k)], 'Done.'] : [null, 'That key is not here.']; }
    if (m = /^press ([a-z0-9+_]+)$/.exec(l)) { const k = combo(m[1]); return k ? [[K(k)], 'Pressed.'] : [null, 'That key is not here.']; }
    return null;
  }
  Phone.on.hands = v => { let a; try { a = JSON.parse(v); } catch { return; } if (a.s === 'shy') { tell('shy'); return; } state = a.s; if (state === 'on') autoOff = false; name = a.name || (state === 'on' ? S.set.btName || 'laptop' : name); if (a.s === 'on' && a.at) { const changed = S.set.btAt !== a.at; S.set.btAt = a.at; if (changed || !S.set.btName) S.set.btName = a.name && a.name !== 'computer' ? String(a.name).slice(0, 40) : 'Computer'; S.set.via = 'bt'; S.save(); } tell(); };
  const start = how => { if (how !== 'auto') autoOff = false; try { N.hands(how || 'start', S.set.btAt || ''); } catch { state = 'none'; tell(); } };
  return {
    get on() { return S.set.via === 'bt'; }, get up() { return state === 'on'; }, get state() { return state; }, get auto() { return !autoOff; }, get name() { return name || S.set.btName || 'Computer'; }, get app() { return app(); }, set change(f) { change = f; }, on(f) { watch1.add(f); }, start, plan, CALL, have: n => !!combo(n),
    get code() { return state === 'on' ? 'online' : state === 'wait' ? 'connecting' : state === 'ready' ? (S.set.btAt ? 'offline' : 'off') : state === 'none' || state === 'off' || state === 'no' || state === 'shy' ? 'blocked' : 'off'; },
    get remembered() { return S.set.btAt || ''; },
    reconnect() { if (!autoOff && state !== 'on' && S.set.via === 'bt' && S.set.btAt) start('auto'); },
    rename(v) { S.set.btName = (v || '').trim().slice(0, 40) || 'Computer'; S.save(); },
    find() { start('find'); }, stop() { autoOff = true; try { N.hands('disconnect', ''); } catch { } state = 'ready'; tell(); }, forget() { autoOff = true; try { N.hands('forget', ''); } catch { } S.set.btAt = ''; S.set.btName = ''; S.save(); name = ''; state = 'ready'; tell(); }, mouse(x, y, b, w) { try { N.mouse(x | 0, y | 0, b | 0, w | 0); } catch { } }, zoom(w) { try { N.zoom(w | 0); } catch { } },
    game(b, x, y, z, r) { try { N.game(b | 0, x | 0, y | 0, z | 0, r | 0); } catch { } },
    words: () => ({ on: 'Connected over Bluetooth', wait: 'Connecting...', ready: 'Not connected. Tap to connect', off: 'Bluetooth is off. Tap to connect', no: 'Bluetooth is not allowed yet. Tap', none: 'This phone cannot be a keyboard' })[state] || 'Tap to connect',
    async press(n) { const k = combo(n); if (!k) throw Error('This computer has no key for that.'); await send([K(k)]); }, async say(s) { const p = plan(s); if (!p) return null; if (!p[0]) return p[1]; await send(p[0]); return p[1]; } };
  Hands.on(() => { if (typeof homeLink === 'function') homeLink(); });
})();
