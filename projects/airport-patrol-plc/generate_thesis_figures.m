function generate_thesis_figures()
%GENERATE_THESIS_FIGURES 生成课程设计论文所需全部配图
%   每张图单独生成一个 figure，并导出为 PNG 至 figures 文件夹
%
%   使用方法：在MATLAB命令窗口运行 generate_thesis_figures

    figDir = fullfile(fileparts(mfilename('fullpath')), 'figures');
    if ~exist(figDir, 'dir')
        mkdir(figDir);
    end

    fprintf('正在生成论文配图...\n');

    gen_fig2_2_control_workflow(figDir);
    gen_fig3_1_system_structure(figDir);
    gen_fig3_2_grid_map(figDir);
    gen_fig3_3_astar_flowchart(figDir);
    gen_fig4_1_main_interface(figDir);
    gen_fig4_2_path_result(figDir);
    gen_fig4_3_robot_simulation(figDir);
    gen_fig4_4_statistics(figDir);
    gen_fig4_5_data_record(figDir);

    fprintf('全部配图已生成至: %s\n', figDir);
end

%% 图2-2 智能巡检控制系统工作流程图
function gen_fig2_2_control_workflow(figDir)
    fig = figure('Name', '图2-2', 'Position', [100, 100, 720, 900], 'Color', 'w');
    ax = axes(fig, 'Position', [0.05, 0.02, 0.9, 0.92]);
    axis(ax, [0, 10, 0, 18]);
    axis(ax, 'off');
    hold(ax, 'on');

    title(ax, '图2-2 智能巡检控制系统工作流程图', 'FontSize', 14, 'FontWeight', 'bold');

    % 流程框 [x, y, w, h, text, shape]  shape: 0=矩形, 1=菱形, 2=圆角, 3=椭圆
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
        drawFlowBox(ax, boxes{i, 1}, boxes{i, 2}, boxes{i, 3}, boxes{i, 4}, boxes{i, 5}, boxes{i, 6});
    end

    cx = 5.0;
    % 主流程竖向箭头
    drawArrow(ax, cx, 16.5, cx, 16.0);
    drawArrow(ax, cx, 15.2, cx, 14.5);
    drawArrow(ax, cx, 13.7, cx, 13.0);
    drawArrow(ax, cx, 12.2, cx, 11.5);
    drawArrow(ax, cx, 10.7, cx, 10.1);
    drawArrow(ax, cx,  9.0, cx,  8.3);

    % 否 -> 报警
    drawArrow(ax, 3.2, 8.5, 2.1, 8.0);
    text(ax, 2.5, 8.7, '否', 'FontSize', 10, 'FontWeight', 'bold');
    % 报警 -> 返回参数设置
    plot(ax, [2.1, 2.1, 1.5], [7.2, 11.8, 11.8], 'k-', 'LineWidth', 1.2);
    drawArrow(ax, 1.5, 12.2, 1.5, 12.0);

    % 是 -> 显示路径
    drawArrow(ax, 6.8, 8.5, 7.9, 8.0);
    text(ax, 7.2, 8.7, '是', 'FontSize', 10, 'FontWeight', 'bold');
    drawArrow(ax, 7.9, 7.2, 7.9, 6.5);
    plot(ax, [7.9, cx, cx], [6.5, 6.5, 6.5], 'k-', 'LineWidth', 1.2);
    drawArrow(ax, cx, 5.7, cx, 5.0);
    drawArrow(ax, cx, 4.2, cx, 3.8);

    % 仿真循环
    drawArrow(ax, cx,  2.7, cx,  2.2);
    % 否 -> 继续仿真（回路）
    drawArrow(ax, 3.2, 3.2, 0.8, 4.6);
    text(ax, 1.8, 4.0, '否', 'FontSize', 10, 'FontWeight', 'bold');
    plot(ax, [0.8, 0.8, 1.8], [4.6, 5.3, 5.3], 'k-', 'LineWidth', 1.2);
    drawArrow(ax, 1.8, 5.7, 1.8, 5.5);

    % 是 -> 记录导出
    drawArrow(ax, 6.8, 3.2, cx, 1.8);
    text(ax, 7.0, 2.5, '是', 'FontSize', 10, 'FontWeight', 'bold');
    drawArrow(ax, cx, 1.2, cx, 0.8);

    exportgraphics(fig, fullfile(figDir, '图2-2_智能巡检控制系统工作流程图.png'), 'Resolution', 300);
    fprintf('  已生成: 图2-2\n');
end

%% 图3-1 航站楼智能巡检系统总体结构图
function gen_fig3_1_system_structure(figDir)
    fig = figure('Name', '图3-1', 'Position', [100, 100, 900, 600], 'Color', 'w');
    ax = axes(fig, 'Position', [0.05, 0.05, 0.9, 0.85]);
    axis(ax, [0, 10, 0, 8]);
    axis(ax, 'off');
    hold(ax, 'on');

    title(ax, '图3-1 航站楼智能巡检系统总体结构图', 'FontSize', 14, 'FontWeight', 'bold');

    % 模块定义 [x, y, w, h, 名称, 颜色]
    modules = {
        1.0, 5.5, 2.0, 1.2, '巡检机器人', [0.3 0.7 0.9];
        1.0, 3.5, 2.0, 1.2, '传感器模块', [0.4 0.8 0.6];
        4.0, 6.5, 2.2, 1.2, '路径规划模块', [0.9 0.6 0.3];
        4.0, 4.5, 2.2, 1.2, '地图建模模块', [0.7 0.5 0.9];
        4.0, 2.5, 2.2, 1.2, '运动控制模块', [0.9 0.4 0.5];
        7.2, 5.5, 2.2, 1.2, '上位机监控界面', [0.3 0.5 0.8];
        7.2, 3.0, 2.2, 1.2, '数据记录模块', [0.5 0.5 0.5];
    };

    for i = 1:size(modules, 1)
        x = modules{i, 1}; y = modules{i, 2};
        w = modules{i, 3}; h = modules{i, 4};
        name = modules{i, 5}; clr = modules{i, 6};
        rectangle(ax, 'Position', [x, y, w, h], 'Curvature', 0.15, ...
            'FaceColor', clr, 'EdgeColor', 'k', 'LineWidth', 1.5);
        text(ax, x + w/2, y + h/2, name, 'HorizontalAlignment', 'center', ...
            'FontSize', 11, 'FontWeight', 'bold', 'Color', 'w');
    end

    % 连接箭头
    drawArrow(ax, 3.0, 6.1, 4.0, 6.8);
    drawArrow(ax, 3.0, 4.1, 4.0, 5.0);
    drawArrow(ax, 3.0, 4.1, 4.0, 3.0);
    drawArrow(ax, 6.2, 6.8, 7.2, 6.1);
    drawArrow(ax, 6.2, 5.0, 7.2, 6.0);
    drawArrow(ax, 6.2, 3.0, 7.2, 3.6);
    drawArrow(ax, 5.1, 6.5, 5.1, 5.7);
    drawArrow(ax, 5.1, 4.5, 5.1, 3.7);
    drawArrow(ax, 8.3, 5.5, 8.3, 4.2);

    % 标注
    text(ax, 3.5, 6.5, '状态反馈', 'FontSize', 8, 'Color', [0.3 0.3 0.3]);
    text(ax, 6.5, 6.5, '监控指令', 'FontSize', 8, 'Color', [0.3 0.3 0.3]);
    text(ax, 5.5, 5.2, '地图数据', 'FontSize', 8, 'Color', [0.3 0.3 0.3]);
    text(ax, 5.5, 3.2, '控制指令', 'FontSize', 8, 'Color', [0.3 0.3 0.3]);

    exportgraphics(fig, fullfile(figDir, '图3-1_航站楼智能巡检系统总体结构图.png'), 'Resolution', 300);
    fprintf('  已生成: 图3-1\n');
end

%% 图3-2 航站楼二维栅格地图模型
function gen_fig3_2_grid_map(figDir)
    [mapGrid, regionMap, points, regionNames] = createTerminalMap();

    fig = figure('Name', '图3-2', 'Position', [100, 100, 700, 650], 'Color', 'w');
    ax = axes(fig, 'Position', [0.08, 0.08, 0.85, 0.82]);
    drawTerminalMapOnAxes(ax, mapGrid, regionMap, points, regionNames, [], [], false);
    title(ax, '图3-2 航站楼二维栅格地图模型', 'FontSize', 14, 'FontWeight', 'bold');

    % 图例
    legendEntries = {'可通行区域', '障碍区域', '起点S', '巡检点P', '终点G'};
    % 添加文字图例
    annotation(fig, 'textbox', [0.02, 0.02, 0.3, 0.15], ...
        'String', {'图例：', '■ 浅色=可通行区域', '■ 深色=障碍区域', ...
        '● 彩色圆=关键点', 'S=入口 P1~P4=巡检点 G=出口'}, ...
        'FontSize', 9, 'EdgeColor', 'none');

    exportgraphics(fig, fullfile(figDir, '图3-2_航站楼二维栅格地图模型.png'), 'Resolution', 300);
    fprintf('  已生成: 图3-2\n');
end

%% 图3-3 A*路径规划算法流程图
function gen_fig3_3_astar_flowchart(figDir)
    fig = figure('Name', '图3-3', 'Position', [100, 100, 700, 800], 'Color', 'w');
    ax = axes(fig, 'Position', [0.05, 0.02, 0.9, 0.92]);
    axis(ax, [0, 10, 0, 16]);
    axis(ax, 'off');
    hold(ax, 'on');

    title(ax, '图3-3 A*路径规划算法流程图', 'FontSize', 14, 'FontWeight', 'bold');

    % 流程框 [x, y, w, h, text, shape]
    % shape: 0=矩形, 1=菱形, 2=圆角, 3=椭圆
    boxes = {
        3.0, 14.5, 4.0, 0.8, '开始', 3;
        2.5, 13.0, 5.0, 0.8, '初始化地图（栅格/障碍）', 2;
        2.5, 11.5, 5.0, 0.8, '设置起点和终点', 2;
        2.0, 10.0, 6.0, 0.8, '计算 f(n) = g(n) + h(n)', 2;
        2.5, 8.5, 5.0, 0.8, '选择代价最小节点', 2;
        2.0, 7.0, 6.0, 1.2, {'判断是否到达', '目标点？'}, 1;
        0.5, 5.0, 3.5, 0.8, '扩展四邻域节点', 2;
        6.0, 5.0, 3.5, 0.8, '回溯生成路径', 2;
        2.5, 3.0, 5.0, 0.8, '输出最优路径', 2;
        3.5, 1.5, 3.0, 0.8, '结束', 3;
    };

    for i = 1:size(boxes, 1)
        x = boxes{i, 1}; y = boxes{i, 2};
        w = boxes{i, 3}; h = boxes{i, 4};
        txt = boxes{i, 5}; shape = boxes{i, 6};
        drawFlowBox(ax, x, y, w, h, txt, shape);
    end

    % 连接箭头
    drawArrow(ax, 5.0, 14.5, 5.0, 13.8);
    drawArrow(ax, 5.0, 13.0, 5.0, 12.3);
    drawArrow(ax, 5.0, 11.5, 5.0, 10.8);
    drawArrow(ax, 5.0, 10.0, 5.0, 9.3);
    drawArrow(ax, 5.0, 8.5, 5.0, 8.2);
    drawArrow(ax, 5.0, 7.0, 5.0, 6.2);
    % 否 -> 扩展
    drawArrow(ax, 3.5, 6.5, 2.25, 5.8);
    text(ax, 2.8, 6.3, '否', 'FontSize', 10, 'FontWeight', 'bold');
    % 扩展 -> 选择最小
    drawArrow(ax, 2.25, 5.0, 2.25, 4.0);
    plot(ax, [2.25, 5.0, 5.0], [4.0, 4.0, 8.5], 'k-', 'LineWidth', 1.2);
    drawArrow(ax, 5.0, 8.5, 5.0, 8.8);
    % 是 -> 回溯
    drawArrow(ax, 6.5, 6.5, 7.75, 5.8);
    text(ax, 7.0, 6.3, '是', 'FontSize', 10, 'FontWeight', 'bold');
    drawArrow(ax, 7.75, 5.0, 7.75, 3.8);
    plot(ax, [7.75, 5.0, 5.0], [3.8, 3.8, 3.8], 'k-', 'LineWidth', 1.2);
    drawArrow(ax, 5.0, 3.0, 5.0, 2.3);

    exportgraphics(fig, fullfile(figDir, '图3-3_A星路径规划算法流程图.png'), 'Resolution', 300);
    fprintf('  已生成: 图3-3\n');
end

%% 图4-1 系统监控主界面
function gen_fig4_1_main_interface(figDir)
    fig = uifigure('Name', '图4-1', 'Position', [50, 50, 1200, 800], ...
        'Color', [0.96 0.96 0.98], 'Resize', 'off');

    uilabel(fig, 'Position', [0, 740, 1200, 50], ...
        'Text', '机场航站楼智能巡检路径规划计算机控制系统', ...
        'FontSize', 18, 'FontWeight', 'bold', 'FontColor', [0.15 0.35 0.65], ...
        'HorizontalAlignment', 'center');
    uilabel(fig, 'Position', [0, 710, 1200, 30], ...
        'Text', '图4-1 系统监控主界面', 'FontSize', 13, 'FontWeight', 'bold', ...
        'HorizontalAlignment', 'center');

    leftPanel = uipanel(fig, 'Title', '参数设置', 'FontWeight', 'bold', ...
        'Position', [10, 120, 220, 580], 'FontSize', 11);
    uilabel(leftPanel, 'Position', [10, 500, 200, 60], 'Text', ...
        sprintf(['起点：入口大厅\n终点：出口\n算法：A*\n速度：1 m/s\n\n' ...
        'P1 安检区  P2 候机区\nP3 设备机房  P4 登机口\n避障：是  动态仿真：是']), ...
        'FontSize', 10);

    mapPanel = uipanel(fig, 'Title', '地图显示区', 'FontWeight', 'bold', ...
        'Position', [240, 200, 560, 500], 'FontSize', 11);
    ax = uiaxes(mapPanel, 'Position', [10, 10, 540, 460]);
    [mapGrid, regionMap, points, regionNames] = createTerminalMap();
    drawTerminalMapOnAxes(ax, mapGrid, regionMap, points, regionNames, [], [], false);

    rightPanel = uipanel(fig, 'Title', '运行状态', 'FontWeight', 'bold', ...
        'Position', [810, 200, 380, 500], 'FontSize', 11);
    uilabel(rightPanel, 'Position', [10, 350, 360, 130], 'Text', ...
        sprintf(['当前算法：A*\n当前目标点：完整巡检路线\n巡检状态：等待规划\n' ...
        '路径长度：-- m\n预计巡检时间：-- s\n已巡检点：0/4\n机器人位置：--\n报警信息：无']), ...
        'FontSize', 10);

    btnLabels = {'生成地图', '开始规划', '开始仿真', '暂停仿真', '复位系统', '导出结果'};
    for i = 1:6
        uibutton(fig, 'Text', btnLabels{i}, ...
            'Position', [30 + (i-1)*125, 70, 110, 35], 'FontSize', 10, 'Enable', 'off');
    end

    tablePanel = uipanel(fig, 'Title', '巡检路径数据记录', 'FontWeight', 'bold', ...
        'Position', [10, 10, 1180, 100], 'FontSize', 10);
    uitable(tablePanel, 'Position', [10, 5, 1160, 60], ...
        'ColumnName', {'序号', '起点', '终点', '路径长度(m)', '预计时间(s)', '经过节点数', '状态'}, ...
        'Data', {1, 'S', 'P1', '--', '--', '--', '等待规划'}, ...
        'ColumnWidth', {50, 60, 60, 100, 100, 90, 150});

    drawnow;
    pause(0.5);
    frame = getframe(fig);
    imwrite(frame.cdata, fullfile(figDir, '图4-1_系统监控主界面.png'));
    close(fig);
    fprintf('  已生成: 图4-1\n');
end

%% 图4-2 巡检路径规划结果图
function gen_fig4_2_path_result(figDir)
    [mapGrid, regionMap, points, regionNames] = createTerminalMap();
    waypoints = [points.start; points.p1; points.p2; points.p3; points.p4; points.goal];
    [fullPath, ~, success, ~] = connect_inspection_path(mapGrid, waypoints, 'A*', true);

    fig = figure('Name', '图4-2', 'Position', [100, 100, 700, 650], 'Color', 'w');
    ax = axes(fig, 'Position', [0.08, 0.08, 0.85, 0.82]);
    drawTerminalMapOnAxes(ax, mapGrid, regionMap, points, regionNames, fullPath, [], true);
    title(ax, '图4-2 巡检路径规划结果图', 'FontSize', 14, 'FontWeight', 'bold');

    metrics = calc_path_metrics(fullPath);
    annotation(fig, 'textbox', [0.55, 0.02, 0.4, 0.12], ...
        'String', {sprintf('算法: A*'), sprintf('规划成功: %d', success), ...
        sprintf('总路径: %.1f m', metrics.totalLength), ...
        sprintf('总时间: %.1f s', metrics.totalTime)}, ...
        'FontSize', 10, 'EdgeColor', [0.5 0.5 0.5], 'BackgroundColor', [1 1 0.9]);

    exportgraphics(fig, fullfile(figDir, '图4-2_巡检路径规划结果图.png'), 'Resolution', 300);
    fprintf('  已生成: 图4-2\n');
end

%% 图4-3 巡检机器人运动仿真界面
function gen_fig4_3_robot_simulation(figDir)
    [mapGrid, regionMap, points, regionNames] = createTerminalMap();
    waypoints = [points.start; points.p1; points.p2; points.p3; points.p4; points.goal];
    [fullPath, segments, ~, ~] = connect_inspection_path(mapGrid, waypoints, 'A*', true);

    % 模拟进行到60%的路径
    simIdx = round(size(fullPath, 1) * 0.6);
    traveledPath = fullPath(1:simIdx, :);
    currPt = fullPath(simIdx, :);

    fig = figure('Name', '图4-3', 'Position', [100, 100, 800, 650], 'Color', 'w');
    ax = axes(fig, 'Position', [0.06, 0.12, 0.62, 0.82]);
    drawTerminalMapOnAxes(ax, mapGrid, regionMap, points, regionNames, fullPath, traveledPath, true);
    drawData = ax.UserData;
    drawData.robotMarker.XData = currPt(2);
    drawData.robotMarker.YData = currPt(1);
    title(ax, '图4-3 巡检机器人运动仿真界面', 'FontSize', 14, 'FontWeight', 'bold');

    % 状态信息面板
    annotation(fig, 'textbox', [0.72, 0.45, 0.25, 0.45], ...
        'String', {'【仿真状态】', ...
        '当前位置: (' num2str(currPt(1)) ',' num2str(currPt(2)) ')', ...
        '巡检状态: 正在前往设备机房', ...
        '已走路径: 绿色实线', ...
        '规划路径: 蓝色实线', ...
        '待巡检点: P3, P4', ...
        '已完成: P1, P2', ...
        '', '进度: 60%'}, ...
        'FontSize', 11, 'EdgeColor', [0.3 0.5 0.8], 'LineWidth', 1.5, ...
        'BackgroundColor', [0.95 0.97 1.0], 'FontWeight', 'bold');

    exportgraphics(fig, fullfile(figDir, '图4-3_巡检机器人运动仿真界面.png'), 'Resolution', 300);
    fprintf('  已生成: 图4-3\n');
end

%% 图4-4 路径长度与巡检时间统计结果
function gen_fig4_4_statistics(figDir)
    [mapGrid, ~, points, ~] = createTerminalMap();
    waypoints = [points.start; points.p1; points.p2; points.p3; points.p4; points.goal];
    [~, segments, ~, ~] = connect_inspection_path(mapGrid, waypoints, 'A*', true);

    segLabels = cell(1, numel(segments));
    segLens = zeros(1, numel(segments));
    segTimes = zeros(1, numel(segments));
    for i = 1:numel(segments)
        segLabels{i} = [segments(i).fromName '→' segments(i).toName];
        segLens(i) = segments(i).length;
        segTimes(i) = segments(i).time;
    end
    totalLen = sum(segLens);
    totalTime = sum(segTimes);

    fig = figure('Name', '图4-4', 'Position', [100, 100, 900, 550], 'Color', 'w');

    subplot(1, 2, 1);
    b1 = bar(segLens, 'FaceColor', [0.3 0.6 0.9]);
    set(gca, 'XTickLabel', segLabels, 'XTickLabelRotation', 30, 'FontSize', 9);
    ylabel('路径长度 (m)');
    title('各段路径长度', 'FontSize', 12);
    grid on;
    for i = 1:numel(segLens)
        text(i, segLens(i) + 0.5, sprintf('%.1f', segLens(i)), ...
            'HorizontalAlignment', 'center', 'FontSize', 9);
    end

    subplot(1, 2, 2);
    b2 = bar(segTimes, 'FaceColor', [0.9 0.5 0.3]);
    set(gca, 'XTickLabel', segLabels, 'XTickLabelRotation', 30, 'FontSize', 9);
    ylabel('巡检时间 (s)');
    title('各段巡检时间', 'FontSize', 12);
    grid on;
    for i = 1:numel(segTimes)
        text(i, segTimes(i) + 0.3, sprintf('%.1f', segTimes(i)), ...
            'HorizontalAlignment', 'center', 'FontSize', 9);
    end

    sgtitle(sprintf('图4-4 路径长度与巡检时间统计结果（总计: %.1f m, %.1f s）', totalLen, totalTime), ...
        'FontSize', 14, 'FontWeight', 'bold');

    exportgraphics(fig, fullfile(figDir, '图4-4_路径长度与巡检时间统计结果.png'), 'Resolution', 300);
    fprintf('  已生成: 图4-4\n');
end

%% 图4-5 巡检数据记录界面
function gen_fig4_5_data_record(figDir)
    [mapGrid, ~, points, ~] = createTerminalMap();
    waypoints = [points.start; points.p1; points.p2; points.p3; points.p4; points.goal];
    [fullPath, segments, success, ~] = connect_inspection_path(mapGrid, waypoints, 'A*', true);
    metrics = calc_path_metrics(fullPath);

    fig = uifigure('Name', '图4-5', 'Position', [100, 100, 900, 500], 'Color', 'w');

    uilabel(fig, 'Position', [0, 450, 900, 40], 'Text', '图4-5 巡检数据记录界面', ...
        'FontSize', 14, 'FontWeight', 'bold', 'HorizontalAlignment', 'center');

    n = numel(segments);
    tableData = cell(n + 1, 7);
    for i = 1:n
        tableData{i, 1} = i;
        tableData{i, 2} = segments(i).fromName;
        tableData{i, 3} = segments(i).toName;
        tableData{i, 4} = sprintf('%.2f', segments(i).length);
        tableData{i, 5} = sprintf('%.2f', segments(i).time);
        tableData{i, 6} = segments(i).nodeCount;
        tableData{i, 7} = segments(i).status;
    end
    tableData{n+1, 1} = '合计';
    tableData{n+1, 2} = '-';
    tableData{n+1, 3} = '-';
    tableData{n+1, 4} = sprintf('%.2f', metrics.totalLength);
    tableData{n+1, 5} = sprintf('%.2f', metrics.totalTime);
    tableData{n+1, 6} = metrics.nodeCount;
    tableData{n+1, 7} = iif(success, '规划成功', '规划失败');

    uitable(fig, 'Position', [50, 100, 800, 320], ...
        'ColumnName', {'序号', '起点', '终点', '路径长度(m)', '预计时间(s)', '经过节点数', '状态'}, ...
        'ColumnWidth', {60, 80, 80, 110, 110, 100, 200}, 'Data', tableData);

    uilabel(fig, 'Position', [50, 20, 800, 70], 'Text', ...
        sprintf(['巡检顺序: 入口大厅 → 安检区 → 候机区 → 设备机房 → 登机口区域 → 出口\n' ...
        '规划结果: %s | 总路径: %.2f m | 总时间: %.2f s | 总节点: %d'], ...
        iif(success, '成功', '失败'), metrics.totalLength, metrics.totalTime, metrics.nodeCount), ...
        'FontSize', 10, 'BackgroundColor', [0.95 1 0.95]);

    drawnow;
    pause(0.3);
    frame = getframe(fig);
    imwrite(frame.cdata, fullfile(figDir, '图4-5_巡检数据记录界面.png'));
    close(fig);
    fprintf('  已生成: 图4-5\n');
end

%% ===================== 绘图辅助函数 =====================

function drawArrow(ax, x1, y1, x2, y2)
    plot(ax, [x1, x2], [y1, y2], 'k-', 'LineWidth', 1.2);
    dx = x2 - x1; dy = y2 - y1;
    len = sqrt(dx^2 + dy^2);
    if len < 0.01, return; end
    ux = dx / len; uy = dy / len;
    arrowLen = 0.15;
    px = -uy; py = ux;
    p1x = x2 - arrowLen * ux + 0.05 * px;
    p1y = y2 - arrowLen * uy + 0.05 * py;
    p2x = x2 - arrowLen * ux - 0.05 * px;
    p2y = y2 - arrowLen * uy - 0.05 * py;
    fill(ax, [x2, p1x, p2x], [y2, p1y, p2y], 'k', 'EdgeColor', 'k');
end

function drawFlowBox(ax, x, y, w, h, txt, shape)
    switch shape
        case 1  % 菱形
            cx = x + w/2; cy = y + h/2;
            px = [cx, x+w, cx, x];
            py = [y, cy, y+h, cy];
            fill(ax, px, py, [1 0.95 0.8], 'EdgeColor', 'k', 'LineWidth', 1.2);
        case 3  % 椭圆
            rectangle(ax, 'Position', [x, y, w, h], 'Curvature', [1, 1], ...
                'FaceColor', [0.8 0.9 1], 'EdgeColor', 'k', 'LineWidth', 1.2);
        otherwise  % 矩形
            rectangle(ax, 'Position', [x, y, w, h], 'Curvature', 0.1, ...
                'FaceColor', [0.85 0.92 1], 'EdgeColor', 'k', 'LineWidth', 1.2);
    end
    if iscell(txt)
        str = strjoin(txt, newline);
    else
        str = txt;
    end
    text(ax, x + w/2, y + h/2, str, 'HorizontalAlignment', 'center', ...
        'VerticalAlignment', 'middle', 'FontSize', 10);
end

function r = iif(cond, t, f)
    if cond, r = t; else, r = f; end
end
