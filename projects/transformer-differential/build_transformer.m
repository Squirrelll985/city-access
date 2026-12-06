%% build_transformer.m  变压器纵联差动保护 Simulink 模型
clear; clc; bdclose all;
mdl = 'TransformerDiffProtection';
if exist([mdl '.slx'],'file'), delete([mdl '.slx']); end
new_system(mdl); open_system(mdl);
set_param(mdl,'StopTime','0.8','SolverType','Fixed-step','Solver','FixedStepDiscrete', ...
    'FixedStep','5e-5','SaveTime','on','SaveOutput','on');

add_block('powerlib/powergui',[mdl '/powergui']);
set_param([mdl '/powergui'],'SimulationMode','discrete','SampleTime','5e-5','Position',[20 20 90 70]);

add_block('powerlib/Electrical Sources/Three-Phase Source',[mdl '/S1']);
set_param([mdl '/S1'],'Voltage','110e3','Frequency','50','InternalConnection','Yg', ...
    'NonIdealSource','on','SpecifyImpedance','on','ShortCircuitLevel','3000e6', ...
    'BaseVoltage','110e3','XRratio','10','Position',[60 140 115 220]);

add_block('powerlib/Elements/Three-Phase Breaker',[mdl '/BRK_HV']);
set_param([mdl '/BRK_HV'],'InitialState','open','External','on','BreakerResistance','0.01', ...
    'SnubberResistance','1e6','SnubberCapacitance','1e-9','Measurements','None', ...
    'Position',[160 140 205 220]);

add_block('powerlib/Measurements/Three-Phase V-I Measurement',[mdl '/CT1']);
set_param([mdl '/CT1'],'VoltageMeasurement','no','CurrentMeasurement','yes', ...
    'OutputType','Complex','PhasorSimulation','off','Position',[260 140 305 220]);

add_block('powerlib/Elements/Three-Phase Transformer (Two Windings)',[mdl '/TR']);
set_param([mdl '/TR'],'NominalPower','[31.5e6 50]','Winding1','[110e3 0.5 0.1]', ...
    'Winding2','[10.5e3 0.5 0.1]','Winding1Connection','Yg','Winding2Connection','Delta (D11)', ...
    'Rm','[500]','Lm','[80]','SetSaturation','on','Saturation','[0 0; 0.008 1.05; 1.0 1.30]','SetInitialFlux','on','InitialFluxes','[0 0 0]', ...
    'Measurements','None','Position',[370 130 450 230]);

add_block('powerlib/Measurements/Three-Phase V-I Measurement',[mdl '/CT2']);
set_param([mdl '/CT2'],'VoltageMeasurement','no','CurrentMeasurement','yes', ...
    'OutputType','Complex','PhasorSimulation','off','Position',[500 140 545 220]);

add_block('powerlib/Elements/Three-Phase Breaker',[mdl '/BRK_LV']);
set_param([mdl '/BRK_LV'],'InitialState','open','External','on','BreakerResistance','0.01', ...
    'SnubberResistance','1e6','SnubberCapacitance','1e-9','Measurements','None', ...
    'Position',[600 140 645 220]);

add_block('powerlib/Elements/Three-Phase PI Section Line',[mdl '/CABLE']);
set_param([mdl '/CABLE'],'Length','5','Frequency','50','Resistances','[0.05 0.5]', ...
    'Inductances','[0.3e-3 1.2e-3]','Capacitances','[0.1e-6 0.1e-6]', ...
    'Position',[700 140 770 220]);

add_block('powerlib/Elements/Three-Phase Series RLC Branch',[mdl '/LOAD']);
set_param([mdl '/LOAD'],'BranchType','RL','Resistance','4.31','Inductance','0.0055', ...
    'Measurements','None','Position',[820 140 875 220]);

for k=1:3
    add_block('powerlib/Elements/Ground',[mdl '/GND' num2str(k)]);
    set_param([mdl '/GND' num2str(k)],'Position',[905 60+70*k 925 80+70*k]);
end

% 区内故障（高压侧套管A相接地）与区外故障（10 kV母线A相接地）
add_block('powerlib/Elements/Three-Phase Fault',[mdl '/F1']);
set_param([mdl '/F1'],'InitialStates','0','FaultA','on','FaultB','off','FaultC','off', ...
    'GroundFault','on','SwitchTimes','[0.3 0.4]','External','on','SwitchStatus','NaN', ...
    'FaultResistance','2','GroundResistance','0.001','Measurements','None', ...
    'Position',[330 300 380 360]);
add_block('powerlib/Elements/Three-Phase Fault',[mdl '/F2']);
set_param([mdl '/F2'],'InitialStates','0','FaultA','on','FaultB','off','FaultC','off', ...
    'GroundFault','on','SwitchTimes','[0.3 0.4]','External','on','SwitchStatus','NaN', ...
    'FaultResistance','2','GroundResistance','0.001','Measurements','None', ...
    'Position',[820 320 870 380]);

connect3 = @(a,b) arrayfun(@(p) add_line(mdl,[a num2str(p)],[b num2str(p)],'autorouting','on'),1:3);
connect3('S1/RConn','BRK_HV/LConn');
connect3('BRK_HV/RConn','CT1/LConn');
connect3('CT1/RConn','TR/LConn');
connect3('TR/RConn','CT2/RConn');
connect3('CT2/LConn','BRK_LV/LConn');
connect3('BRK_LV/RConn','CABLE/LConn');
connect3('CABLE/RConn','LOAD/LConn');
for p=1:3
    add_line(mdl,sprintf('LOAD/RConn%d',p),sprintf('GND%d/LConn1',p),'autorouting','on');
end
connect3('CT1/RConn','F1/LConn');
connect3('CABLE/RConn','F2/LConn');

% ---------------- 差动保护判据 ----------------
add_block('simulink/User-Defined Functions/MATLAB Function',[mdl '/Relay']);
set_param([mdl '/Relay'],'Position',[255 410 395 480]);
code = [ ...
"function [Id, Ir, trip] = fcn(I1, I2)" newline ...
"%#codegen" newline ...
"% per-unit conversion + Y-side phase compensation + DFT + 2nd harmonic restraint" newline ...
"persistent b1 b2 w w2 k cnt lt" newline ...
"N = 400;" newline ...
"I1n = 165.3;  I2n = 1732;" newline ...
"Iset = 0.3;  K = 0.5;  K2 = 0.15;" newline ...
"if isempty(b1)" newline ...
"    b1 = zeros(N,3); b2 = zeros(N,3);" newline ...
"    w  = exp(-1i*2*pi*(0:N-1)'/N);" newline ...
"    w2 = exp(-1i*4*pi*(0:N-1)'/N);" newline ...
"    k = 0; cnt = zeros(1,3); lt = false(1,3);" newline ...
"end" newline ...
"k = k + 1;" newline ...
"i1 = I1(:).'/I1n;  i2 = I2(:).'/I2n;" newline ...
"i1 = (i1 - circshift(i1,[0 -1]))/sqrt(3);" newline ...
"id = i1 + i2;" newline ...
"b1 = [b1(2:N,:); i1];" newline ...
"b2 = [b2(2:N,:); i2];" newline ...
"bd = [b1(2:N,:)+b2(2:N,:); id];" newline ...
"X1 = (2/N)*sum(b1.*w,1);" newline ...
"X2 = (2/N)*sum(b2.*w,1);" newline ...
"Xd = (2/N)*sum(bd.*w,1);" newline ...
"Xd2 = (2/N)*sum(bd.*w2,1);" newline ...
"Id = abs(Xd);" newline ...
"Ir = (abs(X1) + abs(X2))/2;" newline ...
"h2 = abs(Xd2)./(abs(Xd) + 1e-6);" newline ...
"req = (Id > Iset + K*Ir) & (h2 < K2);" newline ...
"if k <= N, req = false(1,3); end" newline ...
"cnt = (cnt + 1).*double(req);" newline ...
"lt = lt | (cnt >= 200);" newline ...
"trip = lt;" newline ...
];
rt = sfroot;
ch = rt.find('-isa','Stateflow.EMChart','Path',[mdl '/Relay']);
ds = ch.find('-isa','Stateflow.Data','-depth',1);
for k=1:numel(ds), delete(ds(k)); end
ins = {'I1','I2'}; outs = {'Id','Ir','trip'};
for k=1:numel(ins)
    d = Stateflow.Data(ch); d.Name = ins{k}; d.Scope = 'Input'; d.Port = k;
end
for k=1:numel(outs)
    d = Stateflow.Data(ch); d.Name = outs{k}; d.Scope = 'Output'; d.Port = k;
end
ch.Script = char(code);

add_line(mdl,'CT1/1','Relay/1','autorouting','on');
add_line(mdl,'CT2/1','Relay/2','autorouting','on');

add_block('simulink/Logic and Bit Operations/Logical Operator',[mdl '/OR']);
set_param([mdl '/OR'],'Operator','or','Inputs','3','Position',[420 430 450 450]);
add_block('simulink/Signal Routing/Demux',[mdl '/DMP']);
set_param([mdl '/DMP'],'Outputs','3','Position',[250 530 262 590]);
add_line(mdl,'Relay/3','DMP/1','autorouting','on');
add_line(mdl,'DMP/1','OR/1','autorouting','on');
add_line(mdl,'DMP/2','OR/2','autorouting','on');
add_line(mdl,'DMP/3','OR/3','autorouting','on');
add_block('simulink/Signal Attributes/Data Type Conversion',[mdl '/DT']);
set_param([mdl '/DT'],'OutDataTypeStr','double','Position',[470 430 510 450]);
add_line(mdl,'OR/1','DT/1','autorouting','on');

% 合闸命令：t=0.1 s 合闸；跳闸命令取反后与合闸命令相与
add_block('simulink/Sources/Step',[mdl '/Close']);
set_param([mdl '/Close'],'Time','0.1','Before','0','After','1','Position',[40 500 80 530]);
add_block('simulink/Logic and Bit Operations/Logical Operator',[mdl '/NOT']);
set_param([mdl '/NOT'],'Operator','not','Position',[530 430 560 450]);
add_line(mdl,'DT/1','NOT/1','autorouting','on');
add_block('simulink/Math Operations/Product',[mdl '/AND1']);
set_param([mdl '/AND1'],'Inputs','2','Position',[600 470 630 500]);
add_line(mdl,'Close/1','AND1/1','autorouting','on');
add_line(mdl,'NOT/1','AND1/2','autorouting','on');
add_line(mdl,'AND1/1','BRK_HV/1','autorouting','on');

add_block('simulink/Sources/Constant',[mdl '/CmdLV']);
set_param([mdl '/CmdLV'],'Value','1','Position',[600 560 640 590]);
add_block('simulink/Math Operations/Product',[mdl '/AND2']);
set_param([mdl '/AND2'],'Inputs','2','Position',[680 470 710 500]);
add_line(mdl,'CmdLV/1','AND2/1','autorouting','on');
add_line(mdl,'NOT/1','AND2/2','autorouting','on');
add_line(mdl,'AND2/1','BRK_LV/1','autorouting','on');

% ---------------- 故障投切 ----------------
add_block('simulink/Sources/Pulse Generator',[mdl '/Pulse']);
set_param([mdl '/Pulse'],'Amplitude','1','Period','1','PulseWidth','10', ...
    'PhaseDelay','0.3','Position',[40 660 80 690]);
cmds = {'Cmd1','Cmd2'};
for i=1:2
    add_block('simulink/Sources/Constant',[mdl '/' cmds{i}]);
    set_param([mdl '/' cmds{i}],'Value','0','Position',[40 715+45*(i-1) 80 745+45*(i-1)]);
    add_block('simulink/Math Operations/Product',[mdl '/P' cmds{i}]);
    set_param([mdl '/P' cmds{i}],'Inputs','2','Position',[120 660+45*(i-1) 150 690+45*(i-1)]);
    add_line(mdl,'Pulse/1',['P' cmds{i} '/1'],'autorouting','on');
    add_line(mdl,[cmds{i} '/1'],['P' cmds{i} '/2'],'autorouting','on');
end
add_line(mdl,'PCmd1/1','F1/1','autorouting','on');
add_line(mdl,'PCmd2/1','F2/1','autorouting','on');

% ---------------- 数据记录 ----------------
logs = {'I1v','CT1/1'; 'I2v','CT2/1'; 'IdX','Relay/1'; 'IrX','Relay/2'; 'tripX','Relay/3'};
pos = [150 300 220 330; 560 300 630 330; 430 540 500 570; ...
       430 600 500 630; 430 660 500 690];
for i=1:size(logs,1)
    nm = logs{i,1};
    add_block('simulink/Sinks/To Workspace',[mdl '/' nm]);
    set_param([mdl '/' nm],'VariableName',nm,'SaveFormat','Timeseries','Position',pos(i,:));
    add_line(mdl,logs{i,2},[nm '/1'],'autorouting','on');
end

a1 = Simulink.Annotation(mdl,sprintf('差动保护区：两侧CT之间的变压器及其引线'));
set_param(a1.Handle,'Position',[330 250 700 282]);
a2 = Simulink.Annotation(mdl,sprintf('110 kV'));
set_param(a2.Handle,'Position',[60 105 115 130]);
a3 = Simulink.Annotation(mdl,sprintf('10 kV'));
set_param(a3.Handle,'Position',[820 105 875 130]);

set_param(mdl,'ZoomFactor','FitSystem');
save_system(mdl,[mdl '.slx']);
fprintf('MODEL BUILT OK\n');
