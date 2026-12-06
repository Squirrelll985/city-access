export type JointState = Record<string, number>;

export type MotionKeyframe = { t: number; joints: JointState };

export type MotionJson = {
  version?: number;
  duration: number;
  keyframes: MotionKeyframe[];
  loop?: boolean;
};

function lerp(a: number, b: number, k: number) {
  return a + (b - a) * k;
}

function lerpJoints(A: JointState, B: JointState, k: number): JointState {
  const keys = new Set([...Object.keys(A), ...Object.keys(B)]);
  const out: JointState = {};
  keys.forEach((key) => {
    const va = A[key] ?? B[key] ?? 0;
    const vb = B[key] ?? A[key] ?? 0;
    out[key] = lerp(va, vb, k);
  });
  return out;
}

/** 按时间 t（秒）采样关节角度（度） */
export function sampleMotion(motion: MotionJson, t: number): JointState {
  const { duration, keyframes, loop } = motion;
  if (!keyframes?.length) return {};
  let time = t;
  if (loop && duration > 0) {
    time = ((t % duration) + duration) % duration;
  } else {
    time = Math.max(0, Math.min(duration, t));
  }
  const sorted = [...keyframes].sort((a, b) => a.t - b.t);
  if (time <= sorted[0].t) return { ...sorted[0].joints };
  if (time >= sorted[sorted.length - 1].t) return { ...sorted[sorted.length - 1].joints };
  for (let i = 0; i < sorted.length - 1; i++) {
    const a = sorted[i];
    const b = sorted[i + 1];
    if (time >= a.t && time <= b.t) {
      const span = b.t - a.t || 1e-6;
      const k = (time - a.t) / span;
      return lerpJoints(a.joints, b.joints, k);
    }
  }
  return { ...sorted[sorted.length - 1].joints };
}

/** 生成用于图表的示例序列（每帧关节值） */
export function sampleSeriesForChart(
  motion: MotionJson,
  samples: number
): { times: number[]; series: Record<string, number[]> } {
  const times: number[] = [];
  const keys = new Set<string>();
  motion.keyframes.forEach((k) => Object.keys(k.joints).forEach((x) => keys.add(x)));
  const series: Record<string, number[]> = {};
  keys.forEach((k) => (series[k] = []));

  const dur = motion.duration || 1;
  const n = Math.max(2, samples);
  for (let i = 0; i < n; i++) {
    const t = (i / (n - 1)) * dur;
    times.push(t);
    const j = sampleMotion(motion, t);
    keys.forEach((k) => series[k].push(j[k] ?? 0));
  }
  return { times, series };
}
