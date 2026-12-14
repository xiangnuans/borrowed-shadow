const fs=require('fs'), path=require('path')
process.chdir(__dirname)
const license=fs.readFileSync(path.join(path.dirname(require.resolve('three')),'../LICENSE'),'utf8')
const js=require('esbuild').buildSync({nodePaths:(process.env.NODE_PATH||'').split(path.delimiter),entryPoints:['viewer.js'],bundle:true,minify:true,write:false,legalComments:'inline'}).outputFiles[0].text
const stage=fs.readFileSync('viewer.html','utf8'), work='../evidence/loong/'
const id=process.argv[2]==='lite'?'Yuxie-lite':'Yuxie'
fs.writeFileSync(work+id+'.html',stage.replace('/*JS*/',()=>js+'\n/*'+license+'*/').replace('GLB64',()=>fs.readFileSync(work+id+'.glb').toString('base64')))
