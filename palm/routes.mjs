import assert from 'node:assert/strict'
import {game} from './game.js'
const orders=['012','021','102','120','201','210']
for(const order of orders){
 const sounds=[]
 const {step,s,down,aim,up}=game(n=>sounds.push(n))
 const wait=n=>{for(let k=0;k<Math.ceil(n*90);k++)step(1/90)}
 aim(-33,-42);down();wait(3);up()
 assert.equal(s.mode,'hunt')
 aim(s.orb.x,s.orb.y);down();aim(s.orb.x+260,s.orb.y-80);wait(3);up()
 assert.equal(s.mode,'tea')
 aim(-33,-289);down();wait(.8);up();wait(1)
 assert.equal(s.mode,'tea')
 aim(343,-193);down();wait(2.5);up()
 assert.equal(s.mode,'canal')
 wait(5);assert.equal(s.lit,0)
 for(const i of order){
  aim(s.lotus[i].homeX,s.lotus[i].homeY);down();wait(2.9);up();wait(.3)
  assert.ok(s.lotus[i].litAt!==null)
 }
 wait(1.5)
 assert.equal(s.mode,'moon');assert.equal(s.lit,3)
 assert.deepEqual(sounds.filter(n=>n.startsWith('bloom')),['bloom1','bloom2','bloom3'])
 aim(36,-137);down();wait(.3);aim(34,371);wait(7);up()
 assert.equal(s.mode,'festival')
 down();up();assert.equal(s.mode,'lure')
 console.log(order,'passed')
}
