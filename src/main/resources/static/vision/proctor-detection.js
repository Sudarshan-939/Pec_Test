/** Local camera framing and object presence only. No recognition, gaze or identity inference. */
import {FilesetResolver,FaceDetector,ObjectDetector} from './vision_bundle.mjs';
export async function createDetector(){
 const files=await FilesetResolver.forVisionTasks('/vision/wasm');
 const face=await FaceDetector.createFromOptions(files,{baseOptions:{modelAssetPath:'/vision/blaze_face_short_range.tflite',delegate:'CPU'},runningMode:'VIDEO',minDetectionConfidence:.55});
 let object;try{object=await ObjectDetector.createFromOptions(files,{baseOptions:{modelAssetPath:'/vision/efficientdet_lite0.tflite',delegate:'CPU'},runningMode:'VIDEO',scoreThreshold:.70,maxResults:5,categoryAllowlist:['cell phone']});}catch(e){face.close();throw e;}
 const sampleCanvas=document.createElement('canvas');sampleCanvas.width=48;sampleCanvas.height=36;const ctx=sampleCanvas.getContext('2d',{willReadFrequently:true});
 return {detect(video,timestamp){
  if(video.readyState<2||!video.videoWidth)return {quality:false,faces:[],phones:[]};
  ctx.drawImage(video,0,0,48,36);const pixels=ctx.getImageData(0,0,48,36).data;let sum=0,square=0;for(let i=0;i<pixels.length;i+=4){let gray=.299*pixels[i]+.587*pixels[i+1]+.114*pixels[i+2];sum+=gray;square+=gray*gray;}const n=pixels.length/4,mean=sum/n,sd=Math.sqrt(Math.max(0,square/n-mean*mean));if(mean<30||mean>238||sd<10)return {quality:false,faces:[],phones:[]};
  const boxes=result=>result.detections.map(d=>({x:d.boundingBox.originX/video.videoWidth,y:d.boundingBox.originY/video.videoHeight,w:d.boundingBox.width/video.videoWidth,h:d.boundingBox.height/video.videoHeight,confidence:d.categories[0].score,label:d.categories[0].categoryName||''}));
  return {quality:true,faces:boxes(face.detectForVideo(video,timestamp)),phones:boxes(object.detectForVideo(video,timestamp)).filter(d=>d.label==='cell phone')};
 },close(){face.close();object.close();}};
}