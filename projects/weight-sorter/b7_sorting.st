(* ============================================================
   B7 基于重量的货物自动分拣系统 —— PLC 控制程序（IEC 61131-3 ST）
   控制器：AB Micro850（CCW / Connected Components Workbench）
   说明：
     1) 本文件为程序骨架，变量与 I/O 点的对应关系在 CCW 的
        I/O 映射中配置（注释中给出对应的 Micro800 地址）；
     2) 通信采用 Modbus TCP，Factory IO 为服务器（502 端口），
        Micro850 用 MSG_MODBUS 指令作为客户端，映射见表 6-1；
     3) 在 CCW 中建立 MainProgram、FB_WeightSort、FB_Cylinder
        三个 POU，把本文件内容分别粘贴到对应 POU 后编译下载。
   ============================================================ *)

(* ---------- 1. 全局变量 ---------- *)
VAR_GLOBAL
    (* 输入变量（在 CCW I/O 映射中绑定到 Micro800 输入点） *)
    xEStop      : BOOL;   (* I:0/0  急停，常闭 *)
    xStart      : BOOL;   (* I:0/1  启动 *)
    xStop       : BOOL;   (* I:0/2  停止，常闭 *)
    xPause      : BOOL;   (* I:0/3  暂停 *)
    xAuto       : BOOL;   (* I:0/4  手/自动 *)
    xPE0        : BOOL;   (* I:0/5  入口工件 *)
    xPE1        : BOOL;   (* I:0/6  称重到位 *)
    xPE2        : BOOL;   (* I:0/7  1 号位 *)
    xPE3        : BOOL;   (* I:0/8  2 号位 *)
    xPE4        : BOOL;   (* I:0/9  3 号位 *)
    xPE5        : BOOL;   (* I:0/10 出口计数 *)
    xSQ1        : BOOL;   (* I:0/11 气缸 1 到位 *)
    xSQ2        : BOOL;   (* I:0/12 *)
    xSQ3        : BOOL;   (* I:0/13 *)
    xVFDErr     : BOOL;   (* I:0/14 变频器故障 *)
    xReset      : BOOL;   (* I:0/15 复位/确认 *)
    iWeightRaw  : INT;    (* I:1/0  称重 0~27648 *)

    (* 输出变量（在 CCW I/O 映射中绑定到 Micro800 输出点） *)
    xKM1        : BOOL;   (* O:0/0 *)
    xYV1        : BOOL;   (* O:0/1 *)
    xYV2        : BOOL;   (* O:0/2 *)
    xYV3        : BOOL;   (* O:0/3 *)
    xHL1        : BOOL;   (* O:0/4 *)
    xHL2        : BOOL;   (* O:0/5 *)
    xHL3        : BOOL;   (* O:0/6 *)
    xHA         : BOOL;   (* O:0/7 *)
    xKM2        : BOOL;   (* O:0/8 *)
    xSpd1       : BOOL;   (* O:0/9 *)
    xSpd2       : BOOL;   (* O:0/10 *)

    (* 内部变量 *)
    xRun        : BOOL;            (* 运行标志 *)
    xFault      : BOOL;            (* 故障标志 *)
    iStep       : INT;             (* 当前步 *)
    iGrade      : INT;             (* 1 轻 2 中 3 重 *)
    rWeight     : REAL;            (* 重量 kg *)
    xStable     : BOOL;            (* 称重稳定 *)
    diCountL    : DINT;            (* 轻件计数 *)
    diCountM    : DINT;
    diCountH    : DINT;
    rTh1        : REAL := 0.50;    (* 分级阈值 1，kg *)
    rTh2        : REAL := 1.50;    (* 分级阈值 2，kg *)
    tonP1       : TON;             (* 推料 1 计时 *)
    tonP2       : TON;
    tonP3       : TON;
    tonStep     : TON;             (* 步超时监视 *)
    xHeartbeat  : BOOL;            (* 通信心跳 *)
END_VAR

(* ---------- 2. 称重滤波与分级功能块 ---------- *)
FUNCTION_BLOCK FB_WeightSort
VAR_INPUT
    xEnable : BOOL;
    iRaw    : INT;
    rTh1    : REAL;
    rTh2    : REAL;
END_VAR
VAR_OUTPUT
    rWeight : REAL;
    iGrade  : INT;
    xStable : BOOL;
END_VAR
VAR
    aBuf  : ARRAY[0..19] OF REAL;
    iIdx  : INT := 0;
    iCnt  : INT := 0;
    i     : INT;
    rSum  : REAL;
    rAvg  : REAL;
    rMin  : REAL;
    rMax  : REAL;
    tonSt : TON;
END_VAR

rWeight := INT_TO_REAL(iRaw) * 3.0 / 27648.0;   (* 0~3 kg *)
aBuf[iIdx] := rWeight;
iIdx := (iIdx + 1) MOD 20;
IF iCnt < 20 THEN
    iCnt := iCnt + 1;
END_IF;

rSum := 0.0; rMin := 3.0; rMax := 0.0;
FOR i := 0 TO 19 DO
    rSum := rSum + aBuf[i];
    IF aBuf[i] < rMin THEN rMin := aBuf[i]; END_IF;
    IF aBuf[i] > rMax THEN rMax := aBuf[i]; END_IF;
END_FOR;
rAvg := rSum / INT_TO_REAL(iCnt);

(* 20 点内极差小于 6 g，且持续 300 ms，判为稳定 *)
tonSt(IN := (rMax - rMin) < 0.006, PT := T#300MS);
xStable := tonSt.Q;

IF xEnable AND xStable THEN
    IF rAvg < rTh1 - 0.01 THEN
        iGrade := 1;
    ELSIF rAvg <= rTh2 + 0.01 THEN
        iGrade := 2;
    ELSE
        iGrade := 3;
    END_IF;
END_IF;

(* ---------- 3. 气缸控制功能块 ---------- *)
FUNCTION_BLOCK FB_Cylinder
VAR_INPUT
    xCmd    : BOOL;     (* 伸出命令 *)
    xPos    : BOOL;     (* 伸出到位 *)
    tExtend : TIME := T#2S;
END_VAR
VAR_OUTPUT
    xOut    : BOOL;     (* 电磁阀输出 *)
    xDone   : BOOL;     (* 动作完成 *)
    xErr    : BOOL;     (* 超时报警 *)
END_VAR
VAR
    tonT : TON;
END_VAR

xOut := xCmd;
xDone := xCmd AND xPos;
tonT(IN := xCmd AND NOT xPos, PT := tExtend);
xErr := tonT.Q;

(* ---------- 4. 主程序 ---------- *)
PROGRAM PRG_MAIN
VAR
    fbW  : FB_WeightSort;
    fbC1 : FB_Cylinder;
    fbC2 : FB_Cylinder;
    fbC3 : FB_Cylinder;
    xPulsePE1 : R_TRIG;
    xPulsePE0 : R_TRIG;
END_VAR

(* 4.1 安全处理：急停优先，任何模式下立即停机 *)
IF NOT xEStop OR xVFDErr THEN
    xFault := TRUE;
    iStep := 0;
    xRun := FALSE;
END_IF;

IF xFault AND xReset THEN
    xFault := FALSE;
END_IF;

(* 4.2 启停与模式 *)
IF xStart AND NOT xStop AND NOT xFault AND xAuto THEN
    xRun := TRUE;
END_IF;
IF NOT xStop OR NOT xAuto THEN
    xRun := FALSE;
    iStep := 0;
END_IF;

(* 4.3 称重与分级（仅自动模式且运行中） *)
fbW(xEnable := xRun, iRaw := iWeightRaw, rTh1 := rTh1, rTh2 := rTh2);
rWeight := fbW.rWeight;
xStable := fbW.xStable;
IF fbW.iGrade > 0 THEN
    iGrade := fbW.iGrade;
END_IF;

xPulsePE0(CLK := xPE0);
xPulsePE1(CLK := xPE1);

(* 4.4 SFC 步序（CASE 实现） *)
IF NOT xRun THEN
    iStep := 0;
END_IF;

CASE iStep OF
0:  (* S0 初始检查 *)
    xKM1 := FALSE; xYV1 := FALSE; xYV2 := FALSE; xYV3 := FALSE;
    xHL3 := xFault;
    IF xRun AND NOT xFault THEN
        iStep := 1;
    END_IF;

1:  (* S1 待机 *)
    xHL1 := TRUE;
    IF xPulsePE0.Q THEN
        iStep := 2;
    END_IF;

2:  (* S2 输送运行、等待称重到位 *)
    xKM1 := TRUE;
    IF xPulsePE1.Q THEN
        iStep := 3;
    END_IF;

3:  (* S3 称重采样 *)
    IF xStable THEN
        iStep := 4;
    END_IF;
    tonStep(IN := TRUE, PT := T#3S);
    IF tonStep.Q THEN
        xFault := TRUE;
    END_IF;

4:  (* S4 分级判断 *)
    tonStep(IN := FALSE);
    CASE iGrade OF
        1: iStep := 10;
        2: iStep := 20;
        3: iStep := 30;
    ELSE
        iStep := 5;
    END_CASE;

10: (* S6a 推料 P1（轻） *)
    fbC1(xCmd := TRUE, xPos := xSQ1);
    xYV1 := fbC1.xOut;
    IF fbC1.xDone THEN
        diCountL := diCountL + 1;
        xYV1 := FALSE;
        fbC1(xCmd := FALSE, xPos := xSQ1);
        iStep := 5;
    END_IF;
    IF fbC1.xErr THEN xFault := TRUE; END_IF;

20: (* S6b 推料 P2（中） *)
    fbC2(xCmd := TRUE, xPos := xSQ2);
    xYV2 := fbC2.xOut;
    IF fbC2.xDone THEN
        diCountM := diCountM + 1;
        xYV2 := FALSE;
        fbC2(xCmd := FALSE, xPos := xSQ2);
        iStep := 5;
    END_IF;
    IF fbC2.xErr THEN xFault := TRUE; END_IF;

30: (* S6c 推料 P3（重） *)
    fbC3(xCmd := TRUE, xPos := xSQ3);
    xYV3 := fbC3.xOut;
    IF fbC3.xDone THEN
        diCountH := diCountH + 1;
        xYV3 := FALSE;
        fbC3(xCmd := FALSE, xPos := xSQ3);
        iStep := 5;
    END_IF;
    IF fbC3.xErr THEN xFault := TRUE; END_IF;

5:  (* S7 复位与计数 *)
    IF NOT xPE1 THEN
        iGrade := 0;
        xHL2 := FALSE;
        iStep := 1;
    END_IF;
END_CASE;

(* 4.5 手动模式：点动（调试用） *)
IF NOT xAuto THEN
    xKM1 := FALSE; xYV1 := FALSE; xYV2 := FALSE; xYV3 := FALSE;
END_IF;

(* 4.6 输出汇总：故障时全部复位 *)
IF xFault OR NOT xEStop THEN
    xKM1 := FALSE; xKM2 := FALSE;
    xYV1 := FALSE; xYV2 := FALSE; xYV3 := FALSE;
    xHL1 := FALSE; xHL2 := FALSE; xHL3 := TRUE; xHA := TRUE;
END_IF;

(* 4.7 指示灯 *)
xHL1 := xRun AND NOT xFault;
xHL2 := NOT xAuto;

END_PROGRAM
