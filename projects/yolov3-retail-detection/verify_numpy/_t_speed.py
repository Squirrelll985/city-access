import os, sys, time, json
import cv2, numpy as np, yaml
sys.path.insert(0, os.getcwd())
from npinfer import YOLOv3TinyNumpy
SRC = os.path.abspath(os.path.join(os.getcwd(), "..", "train"))
with open(os.path.join(SRC,"cfgs","yolov3_tiny.yaml"), encoding="utf-8") as f:
    yolo = yaml.safe_load(f)["yolo"]
names=[ln.strip() for ln in open(os.path.join(SRC,"data","supermarket.name"),encoding="utf-8") if ln.strip()]
yolo["anchors"]=np.array([[int(v) for v in p.split(",")] for p in yolo["anchors"].split()])
yolo["mask"]=np.array([[int(v) for v in p.split(",")] for p in yolo["mask"].split()])
yolo["strides"]=[int(v) for v in yolo["strides"].split(",")]
t0=time.time()
m=YOLOv3TinyNumpy(os.path.join(SRC,"yolov3_tiny_mAP-0.7465.h5"), anchors=yolo["anchors"], mask=yolo["mask"], strides=yolo["strides"], num_classes=len(names), score_threshold=0.5, iou_threshold=0.5, max_boxes=100)
print("load %.2fs"%(time.time()-t0))
img_dir=os.path.join(SRC,"data","supermarket","img")
for fn in ["donut_1.png","football_155.png","basketball_401.png"]:
    b=np.fromfile(os.path.join(img_dir,fn),dtype=np.uint8); im=cv2.imdecode(b,cv2.IMREAD_COLOR)
    im=cv2.cvtColor(im,cv2.COLOR_BGR2RGB); h,w=im.shape[:2]
    scale=min(416/w,416/h); nw,nh=int(scale*w),int(scale*h)
    r=cv2.resize(im,(nw,nh)); pad=np.full((416,416,3),127,np.uint8)
    dw,dh=(416-nw)//2,(416-nh)//2; pad[dh:nh+dh,dw:nw+dw]=r
    t0=time.time(); bx,sc,cl=m.predict(pad,416); dt=(time.time()-t0)*1000
    print(fn, im.shape, "boxes",len(bx), "%.0fms"%dt, [(names[int(c)],round(float(s),2)) for s,c in zip(sc[:6],cl[:6])])
