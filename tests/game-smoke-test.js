const fs = require('fs');
const vm = require('vm');
const assert = require('assert');

const html = fs.readFileSync('app/src/main/assets/index.html', 'utf8');
const scriptStart = html.indexOf('<script>') + 8;
const scriptEnd = html.lastIndexOf('</script>');
assert(scriptEnd > scriptStart, 'Script principal do jogo não encontrado');
const gameScript = html.slice(scriptStart, scriptEnd);
const elements = {};
function element(id) {
  if (!elements[id]) elements[id] = {
    id, style: {}, handlers: {}, innerHTML: '',
    addEventListener(name, fn) { this.handlers[name] = fn; },
    click() { if (this.handlers.click) this.handlers.click(); else if (this.onclick) this.onclick(); }
  };
  return elements[id];
}
const ctx2d = {
  fillRect(){}, beginPath(){}, moveTo(){}, lineTo(){}, fill(){}, fillText(){},
  set fillStyle(v){}, set font(v){}, set textAlign(v){}
};
element('c').getContext = () => ctx2d;
const raf = [];
const listeners = {};
const document = { getElementById: element };
const sandbox = {
  document, elements, window: { addEventListener(n,fn){listeners[n]=fn;} },
  addEventListener(n,fn){listeners[n]=fn;},
  requestAnimationFrame(fn){raf.push(fn);},
  console, Math
};
vm.createContext(sandbox);
vm.runInContext(gameScript + `
  if (LV.length !== 5) throw new Error('Esperadas cinco fases');
  if (!P || !E.length) throw new Error('Estado inicial não carregou');
  start();
  if (!run || ov.style.display !== 'none') throw new Error('Botão Jogar não inicia a partida');
  const startX = P.x;
  keys.R = 1; step(); keys.R = 0;
  if (!(P.x > startX)) throw new Error('Movimento para direita falhou');
  elements.L.onpointerdown();
  if (!keys.L) throw new Error('Controle de toque não pressionou');
  elements.L.onpointerup();
  if (keys.L) throw new Error('Controle de toque não soltou');
  P.ground = true; keys.U = 1; step(); keys.U = 0;
  if (!(P.vy < 0)) throw new Error('Pulo não funcionou');
  const beforeDeaths = deaths; die();
  if (deaths !== beforeDeaths + 1 || P.x !== 14) throw new Error('Reinício após morte falhou');
  for (let expected = 1; expected < 5; expected++) {
    const door = E.find(e => e.t === 'd');
    P.x = door.x - 10; P.y = 212; P.vy = 0; keys = {};
    step();
    if (lv !== expected) throw new Error('Transição para fase ' + (expected + 1) + ' falhou');
  }
  const lastDoor = E.find(e => e.t === 'd');
  P.x = 410; P.y = 212; P.vy = 0; step();
  const movedDoor = E.find(e => e.t === 'd');
  if (movedDoor.x !== 20) throw new Error('Armadilha da porta móvel não ativou');
  P.x = 15; P.y = 212; P.vy = 0; step();
  if (run || !ov.innerHTML.includes('Você venceu')) throw new Error('Vitória final não foi exibida');
`, sandbox, { filename: 'fase-maldita-smoke.js' });
console.log('OK: inicialização, movimento, toque, pulo, morte/reinício, cinco fases, porta falsa e vitória.');
