const fs=require('fs'), esbuild=require('esbuild'), path=require('path');
const js = esbuild.buildSync({nodePaths:(process.env.NODE_PATH||'').split(path.delimiter), entryPoints:['play.js'], bundle:true,minify:true,write:false,loader:{'.glb':'binary','.jpg':'dataurl','.webp':'dataurl'},legalComments:'inline'}).outputFiles[0].text;
const license=fs.readFileSync(path.join(path.dirname(require.resolve('three')),'../LICENSE'),'utf8');
const template=fs.readFileSync('index.html','utf8');
fs.writeFileSync('build.html',template.replace('/*GAME*/',()=>js+'\n/*'+license+'*/'));
