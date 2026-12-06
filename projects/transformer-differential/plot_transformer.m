%% plot_transformer.m
clear; clc; close all; bdclose all;
load('tr_results.mat');
set(0,'DefaultAxesFontName','SimHei','DefaultTextFontName','SimHei', ...
      'DefaultAxesFontSize',9,'DefaultLineLineWidth',1.1);
c = [0.85 0.16 0.16; 0.10 0.55 0.20; 0.10 0.30 0.80];

mdl = 'TransformerDiffProtection'; load_system(mdl); open_system(mdl);
set_param(mdl,'PaperPositionMode','auto','PaperOrientation','landscape');
print(['-s' mdl],'-dpng','-r220','fig_tr_model.png');
close_system(mdl,0);

% ---- 图2 正常负荷 / 区外故障 ----
f = figure('Visible','off');
subplot(2,1,1);
plot(res(1).t, res(1).Id(:,1),'Color',c(1,:)); hold on; grid on;
plot(res(1).t, res(1).Ir(:,1),'Color',c(3,:));
xlabel('t / s'); ylabel('标幺值'); title('(a) 正常负荷运行');
legend({'I_d','I_r'},'Location','northeast'); xlim([0 0.4]); ylim([-0.1 1.2]);
subplot(2,1,2);
plot(res(4).t, res(4).Id(:,1),'Color',c(1,:)); hold on; grid on;
plot(res(4).t, res(4).Ir(:,1),'Color',c(3,:));
xlabel('t / s'); ylabel('标幺值'); title('(b) 区外A相接地（穿越性故障）');
legend({'I_d','I_r'},'Location','northeast'); xlim([0 0.4]); ylim([-0.1 1.6]);
savefig(f,'fig_tr_normal_ext');

% ---- 图3 区内故障动作 ----
f = figure('Visible','off');
subplot(2,1,1);
plot(res(3).t, res(3).Id(:,1),'Color',c(1,:)); hold on; grid on;
plot(res(3).t, res(3).Ir(:,1),'Color',c(3,:));
xlabel('t / s'); ylabel('标幺值'); title('(a) 区内A相接地：差动电流与制动电流');
legend({'I_d','I_r'},'Location','northeast'); xlim([0.25 0.45]);
subplot(2,1,2);
plot(res(3).t, double(res(3).trip(:,1)),'Color',c(1,:)); hold on; grid on;
plot(res(3).t, double(res(3).trip(:,2)),'Color',c(2,:));
plot(res(3).t, res(3).I1(:,1)/165.3,'Color',c(3,:));
xlabel('t / s'); ylabel('信号 / 标幺值'); title('(b) 动作信号与高压侧电流');
legend({'A相跳闸','B相跳闸','I_1,A'},'Location','northeast'); xlim([0.25 0.45]);
savefig(f,'fig_tr_trip');

% ---- 图4 励磁涌流与二次谐波制动 ----
r = res(2); N = 400;
i1 = r.I1/165.3; i2 = r.I2/1732;
i1c = (i1 - circshift(i1,[0 -1]))/sqrt(3);
id = i1c + i2;
w  = exp(-1i*2*pi*(0:N-1)'/N);
w2 = exp(-1i*4*pi*(0:N-1)'/N);
Id = zeros(size(id)); H2 = zeros(size(id));
for k = N:size(id,1)
    seg = id(k-N+1:k,:);
    Xd = (2/N)*sum(seg.*w,1);
    X2 = (2/N)*sum(seg.*w2,1);
    Id(k,:) = abs(Xd);
    H2(k,:) = abs(X2)./(abs(Xd)+1e-6);
end
f = figure('Visible','off');
subplot(3,1,1);
plot(r.t, r.I1(:,1),'Color',c(1,:)); hold on; grid on;
plot(r.t, r.I1(:,2),'Color',c(2,:)); plot(r.t, r.I1(:,3),'Color',c(3,:));
xlim([0.09 0.25]); xlabel('t / s'); ylabel('I_1 / A');
title('(a) 空载合闸时高压侧三相电流'); legend({'A','B','C'},'Location','northeast');
subplot(3,1,2);
plot(r.t, Id(:,1),'Color',c(1,:)); hold on; grid on;
yline(0.3,'k--'); xlim([0.09 0.25]); xlabel('t / s'); ylabel('I_d / pu');
title('(b) 差动电流（虚线为 0.3 pu 动作门槛）');
subplot(3,1,3);
plot(r.t, H2(:,1),'Color',c(3,:)); hold on; grid on;
yline(0.15,'k--'); xlim([0.09 0.25]); ylim([0 0.6]);
xlabel('t / s'); ylabel('二次谐波比');
title('(c) 二次谐波含量（虚线为 15% 闭锁定值）');
savefig(f,'fig_tr_inrush');

% ---- 图5 动作特性平面 ----
f = figure('Visible','off'); hold on; grid on;
for k=1:4
    plot(res(k).Ir(:), res(k).Id(:), '.', 'Color', c(min(k,3),:), 'MarkerSize',2);
end
Ir = linspace(0,2,100);
plot(Ir, 0.3+0.5*Ir,'k--','LineWidth',1.2);
xlabel('I_r / pu'); ylabel('I_d / pu'); xlim([0 1.6]); ylim([0 2]);
title('变压器差动保护动作特性');
legend({'正常负荷','励磁涌流','区内故障','区外故障','动作边界'},'Location','northwest');
savefig(f,'fig_tr_plane');
fprintf('TR FIG DONE\n');

function savefig(f, name)
    set(f,'Units','centimeters','Position',[2 2 15 9],'Color','w');
    exportgraphics(f,[name '.png'],'Resolution',220);
    close(f);
end
