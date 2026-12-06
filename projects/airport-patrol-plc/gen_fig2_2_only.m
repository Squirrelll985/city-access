%GEN_FIG2_2_ONLY 单独生成图2-2 智能巡检控制系统工作流程图
figDir = fullfile(fileparts(mfilename('fullpath')), 'figures');
if ~exist(figDir, 'dir')
    mkdir(figDir);
end

fig = figure('Name', '图2-2', 'Position', [100, 100, 720, 900], 'Color', 'w');
ax = axes(fig, 'Position', [0.05, 0.02, 0.9, 0.92]);
axis(ax, [0, 10, 0, 18]);
axis(ax, 'off');
hold(ax, 'on');
title(ax, '图2-2 智能巡检控制系统工作流程图', 'FontSize', 14, 'FontWeight', 'bold');

boxes = {
    3.2, 16.5, 3.6, 0.7, '开始', 3;
    1.8, 15.2, 6.4, 0.8, '系统初始化，启动上位机监控界面', 2;
    1.8, 13.7, 6.4, 0.8, '生成航站楼二维栅格地图', 2;
    1.5, 12.2, 6.8, 0.8, '设置巡检参数（起终点/算法/巡检点/速度）', 2;
    1.8, 10.7, 6.4, 0.8, '执行多目标路径规划（A*或Dijkstra）', 2;
    1.5,  9.0, 6.8, 1.1, {'路径规划', '是否成功？'}, 1;
    0.3,  7.2, 3.6, 0.8, '显示报警并重新配置', 2;
    6.1,  7.2, 3.6, 0.8, '显示规划路径与统计数据', 2;
    1.8,  5.7, 6.4, 0.8, '启动巡检机器人运动仿真', 2;
    1.5,  4.2, 6.8, 0.8, '实时更新机器人位置与巡检状态', 2;
    1.5,  2.7, 6.8, 1.1, {'是否完成全部', '巡检任务？'}, 1;
    1.8,  1.2, 6.4, 0.8, '记录巡检数据并导出结果', 2;
    3.2,  0.1, 3.6, 0.7, '结束', 3;
};

for i = 1:size(boxes, 1)
    drawFlowBox2(ax, boxes{i, 1}, boxes{i, 2}, boxes{i, 3}, boxes{i, 4}, boxes{i, 5}, boxes{i, 6});
end

cx = 5.0;
drawArrow2(ax, cx, 16.5, cx, 16.0);
drawArrow2(ax, cx, 15.2, cx, 14.5);
drawArrow2(ax, cx, 13.7, cx, 13.0);
drawArrow2(ax, cx, 12.2, cx, 11.5);
drawArrow2(ax, cx, 10.7, cx, 10.1);
drawArrow2(ax, cx,  9.0, cx,  8.3);
drawArrow2(ax, 3.2, 8.5, 2.1, 8.0);
text(ax, 2.5, 8.7, '否', 'FontSize', 10, 'FontWeight', 'bold');
plot(ax, [2.1, 2.1, 1.5], [7.2, 11.8, 11.8], 'k-', 'LineWidth', 1.2);
drawArrow2(ax, 1.5, 12.2, 1.5, 12.0);
drawArrow2(ax, 6.8, 8.5, 7.9, 8.0);
text(ax, 7.2, 8.7, '是', 'FontSize', 10, 'FontWeight', 'bold');
drawArrow2(ax, 7.9, 7.2, 7.9, 6.5);
plot(ax, [7.9, cx, cx], [6.5, 6.5, 6.5], 'k-', 'LineWidth', 1.2);
drawArrow2(ax, cx, 5.7, cx, 5.0);
drawArrow2(ax, cx, 4.2, cx, 3.8);
drawArrow2(ax, cx,  2.7, cx,  2.2);
drawArrow2(ax, 3.2, 3.2, 0.8, 4.6);
text(ax, 1.8, 4.0, '否', 'FontSize', 10, 'FontWeight', 'bold');
plot(ax, [0.8, 0.8, 1.8], [4.6, 5.3, 5.3], 'k-', 'LineWidth', 1.2);
drawArrow2(ax, 1.8, 5.7, 1.8, 5.5);
drawArrow2(ax, 6.8, 3.2, cx, 1.8);
text(ax, 7.0, 2.5, '是', 'FontSize', 10, 'FontWeight', 'bold');
drawArrow2(ax, cx, 1.2, cx, 0.8);

exportgraphics(fig, fullfile(figDir, '图2-2_智能巡检控制系统工作流程图.png'), 'Resolution', 300);
fprintf('图2-2 已保存至: %s\n', figDir);

function drawArrow2(ax, x1, y1, x2, y2)
    plot(ax, [x1, x2], [y1, y2], 'k-', 'LineWidth', 1.2);
    dx = x2 - x1; dy = y2 - y1;
    len = sqrt(dx^2 + dy^2);
    if len < 0.01, return; end
    ux = dx / len; uy = dy / len;
    arrowLen = 0.15;
    px = -uy; py = ux;
    fill(ax, [x2, x2-arrowLen*ux+0.05*px, x2-arrowLen*ux-0.05*px], ...
        [y2, y2-arrowLen*uy+0.05*py, y2-arrowLen*uy-0.05*py], 'k', 'EdgeColor', 'k');
end

function drawFlowBox2(ax, x, y, w, h, txt, shape)
    switch shape
        case 1
            cx = x + w/2; cy = y + h/2;
            fill(ax, [cx, x+w, cx, x], [y, cy, y+h, cy], [1 0.95 0.8], 'EdgeColor', 'k', 'LineWidth', 1.2);
        case 3
            rectangle(ax, 'Position', [x, y, w, h], 'Curvature', [1, 1], ...
                'FaceColor', [0.8 0.9 1], 'EdgeColor', 'k', 'LineWidth', 1.2);
        otherwise
            rectangle(ax, 'Position', [x, y, w, h], 'Curvature', 0.1, ...
                'FaceColor', [0.85 0.92 1], 'EdgeColor', 'k', 'LineWidth', 1.2);
    end
    if iscell(txt), str = strjoin(txt, newline); else, str = txt; end
    text(ax, x + w/2, y + h/2, str, 'HorizontalAlignment', 'center', ...
        'VerticalAlignment', 'middle', 'FontSize', 10);
end
