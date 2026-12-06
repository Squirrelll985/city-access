%% run_transformer.m  变压器差动保护四种工况
clear; clc; bdclose all;
mdl = 'TransformerDiffProtection';
load_system(mdl);
logf = fopen('tr_log.txt','w','n','UTF-8');
names = {'正常负荷运行','空载合闸励磁涌流','区内A相接地','区外A相接地'};
sets  = {[1 0 0], [0 0 0], [1 1 0], [1 0 1]};   % [CmdLV Cmd1(区内) Cmd2(区外)]
res = repmat(struct('name','','t',[],'I1',[],'I2',[],'Id',[],'Ir',[],'trip',[]),1,4);
for i=1:4
    set_param([mdl '/CmdLV'],'Value',num2str(sets{i}(1)));
    set_param([mdl '/Cmd1'],'Value',num2str(sets{i}(2)));
    set_param([mdl '/Cmd2'],'Value',num2str(sets{i}(3)));
    out = sim(mdl);
    r.name = names{i}; r.t = out.IdX.Time(:);
    r.I1 = getlog(out,'I1v'); r.I2 = getlog(out,'I2v');
    r.Id = getlog(out,'IdX'); r.Ir = getlog(out,'IrX'); r.trip = getlog(out,'tripX');
    res(i) = r;
    w0 = r.t>0.15 & r.t<0.29;  w1 = r.t>0.32 & r.t<0.40;
    fprintf(logf,'== %s\n', r.name);
    fprintf(logf,'  合闸后: Id=[%.3f %.3f %.3f]pu  Ir=[%.3f %.3f %.3f]pu\n', ...
        mean(r.Id(w0,:)), mean(r.Ir(w0,:)));
    fprintf(logf,'  故障后: maxId=%.3fpu  maxIr=%.3fpu\n', max(max(r.Id(w1,:))), max(max(r.Ir(w1,:))));
    if any(r.trip(:)>0)
        fprintf(logf,'  动作时刻 t=%.4f s\n', r.t(find(any(r.trip>0,2),1)));
    else
        fprintf(logf,'  不动作\n');
    end
    fprintf(logf,'  |I1|max=%.0fA  |I2|max=%.0fA\n', max(max(abs(r.I1))), max(max(abs(r.I2))));
end
fclose(logf);
save('tr_results.mat','res','names');
disp('SIM DONE');

function Y = getlog(out,name)
    ts = out.(name);
    D = ts.Data;
    if ndims(D) == 3, D = permute(D,[3 2 1]); end
    Y = reshape(D, numel(ts.Time), []);
end
