export type MuscleInfo = {
  id: string;
  name: string;
  origin: string;
  insertion: string;
  action: string;
};

export const MUSCLE_INFO: Record<string, MuscleInfo> = {
  biceps_L: {
    id: 'biceps_L',
    name: '肱二头肌（左）',
    origin: '肩胛骨盂上结节与喙突',
    insertion: '桡骨粗隆',
    action: '屈肘、前臂旋后'
  },
  triceps_L: {
    id: 'triceps_L',
    name: '肱三头肌（左）',
    origin: '肩胛骨与肱骨后面',
    insertion: '尺骨鹰嘴',
    action: '伸肘'
  },
  deltoid_L: {
    id: 'deltoid_L',
    name: '三角肌（左）',
    origin: '锁骨外侧、肩峰、肩胛冈',
    insertion: '肱骨三角肌粗隆',
    action: '肩关节外展、前屈、后伸'
  },
  rectus_femoris_L: {
    id: 'rectus_femoris_L',
    name: '股直肌（左）',
    origin: '髂前下棘',
    insertion: '髌骨与胫骨',
    action: '屈髋伸膝'
  },
  gastrocnemius_L: {
    id: 'gastrocnemius_L',
    name: '腓肠肌（左）',
    origin: '股骨内外侧髁后面',
    insertion: '跟骨（经跟腱）',
    action: '跖屈踝关节、屈膝'
  },
  biceps_R: {
    id: 'biceps_R',
    name: '肱二头肌（右）',
    origin: '肩胛骨盂上结节与喙突',
    insertion: '桡骨粗隆',
    action: '屈肘、前臂旋后'
  },
  triceps_R: {
    id: 'triceps_R',
    name: '肱三头肌（右）',
    origin: '肩胛骨与肱骨后面',
    insertion: '尺骨鹰嘴',
    action: '伸肘'
  },
  deltoid_R: {
    id: 'deltoid_R',
    name: '三角肌（右）',
    origin: '锁骨外侧、肩峰、肩胛冈',
    insertion: '肱骨三角肌粗隆',
    action: '肩关节外展、前屈、后伸'
  },
  rectus_femoris_R: {
    id: 'rectus_femoris_R',
    name: '股直肌（右）',
    origin: '髂前下棘',
    insertion: '髌骨与胫骨',
    action: '屈髋伸膝'
  },
  gastrocnemius_R: {
    id: 'gastrocnemius_R',
    name: '腓肠肌（右）',
    origin: '股骨内外侧髁后面',
    insertion: '跟骨（经跟腱）',
    action: '跖屈踝关节、屈膝'
  }
};
