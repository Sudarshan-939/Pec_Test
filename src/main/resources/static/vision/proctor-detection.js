/** Local camera framing and object presence only. No recognition, gaze or identity inference. */
import {FilesetResolver,FaceDetector,ObjectDetector} from './vision_bundle.mjs';
/** Download in 2 MiB HTTP ranges to stay below serverless response payload limits. */
async function rangeBytes(url){const block=2*1024*1024;let total=0,offset=0,out;do{const r=await fetch(url,{headers:{Range:'bytes='+offset+'-'+(offset+block-1)}});if(!r.ok)throw Error('Local model download unavailable');const data=new Uint8Array(await r.arrayBuffer());if(r.status===200&&offset===0)return data;const m=/^bytes (\d+)-(\d+)\/(\d+)$/.exec(r.headers.get('content-range')||'');if(r.status!==206||!m||Number(m[1])!==offset||Number(m[2])-offset+1!==data.length)throw Error('Invalid model range response');if(!out){total=Number(m[3]);if(total>20*1024*1024)throw Error('Model exceeds size limit');out=new Uint8Array(total);}if(Number(m[3])!==total||offset+data.length>total)throw Error('Model range mismatch');out.set(data,offset);offset+=data.length;}while(offset<total);return out;}
export async function createDetector({chunked=false}={}){
 const files=await FilesetResolver.forVisionTasks('/vision/wasm');let blobUrl=null,face=null,object;
 try{
  if(chunked){const wasm=await rangeBytes(files.wasmBinaryPath);blobUrl=URL.createObjectURL(new Blob([wasm],{type:'application/wasm'}));files.wasmBinaryPath=blobUrl;}
  const model=async path=>chunked?{modelAssetBuffer:await rangeBytes(path),delegate:'CPU'}:{modelAssetPath:path,delegate:'CPU'};
  face=await FaceDetector.createFromOptions(files,{baseOptions:await model('/vision/blaze_face_short_range.tflite'),runningMode:'VIDEO',minDetectionConfidence:.55});
  object=await ObjectDetector.createFromOptions(files,{baseOptions:await model('/vision/efficientdet_lite0.tflite'),runningMode:'VIDEO',scoreThreshold:.70,maxResults:5,categoryAllowlist:['cell phone']});
 }catch(e){face?.close();throw e;}finally{if(blobUrl)URL.revokeObjectURL(blobUrl);}
 const sampleCanvas=document.createElement('canvas');sampleCanvas.width=48;sampleCanvas.height=36;const ctx=sampleCanvas.getContext('2d',{willReadFrequently:true});
 return {detect(video,timestamp){
  if(video.readyState<2||!video.videoWidth)return {quality:false,faces:[],phones:[]};
  ctx.drawImage(video,0,0,48,36);const pixels=ctx.getImageData(0,0,48,36).data;let sum=0,square=0;for(let i=0;i<pixels.length;i+=4){let gray=.299*pixels[i]+.587*pixels[i+1]+.114*pixels[i+2];sum+=gray;square+=gray*gray;}const n=pixels.length/4,mean=sum/n,sd=Math.sqrt(Math.max(0,square/n-mean*mean));if(mean<30||mean>238||sd<10)return {quality:false,faces:[],phones:[]};
  const boxes=result=>result.detections.map(d=>({x:d.boundingBox.originX/video.videoWidth,y:d.boundingBox.originY/video.videoHeight,w:d.boundingBox.width/video.videoWidth,h:d.boundingBox.height/video.videoHeight,confidence:d.categories[0].score,label:d.categories[0].categoryName||''}));
  return {quality:true,faces:boxes(face.detectForVideo(video,timestamp)),phones:boxes(object.detectForVideo(video,timestamp)).filter(d=>d.label==='cell phone')};
 },close(){face.close();object.close();}};
}