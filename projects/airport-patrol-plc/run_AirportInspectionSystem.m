function run_AirportInspectionSystem()
%RUN_AIRPORTINSPECTIONSYSTEM 机场航站楼智能巡检路径规划系统主程序
%   启动交互式监控界面，支持A*/Dijkstra路径规划与机器人运动仿真
%
%   使用方法：在MATLAB命令窗口运行 run_AirportInspectionSystem

    % ========== 系统状态 ==========
    app = struct();
    app.mapGrid = [];
    app.regionMap = [];
    app.points = [];
    app.regionNames = {};
    app.fullPath = [];
    app.segments = [];
    app.metrics = struct('totalLength', 0, 'totalTime', 0, 'nodeCount', 0);
    app.simState = struct('frameIdx', 1, 'pauseFlag', false, 'running', false, ...
        'traveledPath', [], 'timer', []);
    app.robotSpeed = 1;
    app.gridDist = 1;

    % ========== 创建主窗口 1200×850 ==========
    figW = 1200;
    figH = 850;
    fig = uifigure('Name', '机场航站楼智能巡检路径规划系统', ...
        'Position', [80, 40, figW, figH], ...
        'Color', [0.96 0.96 0.98], ...
        'Resize', 'off');
    app.fig = fig;

    mainBottom = 175;
    mainHeight = figH - 60 - mainBottom;

    % ========== 顶部标题栏 ==========
    titlePanel = uipanel(fig, 'Position', [0, figH - 60, figW, 60], ...
        'BackgroundColor', [0.15 0.35 0.65], 'BorderType', 'none');
    uilabel(titlePanel, 'Position', [20, 10, figW - 40, 40], ...
        'Text', '机场航站楼智能巡检路径规划计算机控制系统', ...
        'FontSize', 20, 'FontColor', 'w', 'FontWeight', 'bold', ...
        'HorizontalAlignment', 'center');

    % ========== 左侧参数设置区（GridLayout 自适应布局） ==========
    leftPanel = uipanel(fig, 'Title', '参数设置', 'FontWeight', 'bold', ...
        'Position', [10, mainBottom, 250, mainHeight], 'FontSize', 12);
    leftGrid = uigridlayout(leftPanel, [12, 2]);
    leftGrid.RowHeight = {24, 30, 24, 30, 22, 26, 26, 26, 26, 26, 26, '1x'};
    leftGrid.ColumnWidth = {80, '1x'};
    leftGrid.Padding = [8, 14, 8, 8];
    leftGrid.RowSpacing = 5;
    leftGrid.ColumnSpacing = 6;

    uilabel(leftGrid, 'Text', '起点选择', 'FontWeight', 'bold');
    app.ddStart = uidropdown(leftGrid, ...
        'Items', {'入口大厅', '安检区', '候机区', '设备机房', '登机口区域', '出口'}, ...
        'Value', '入口大厅');

    uilabel(leftGrid, 'Text', '终点选择', 'FontWeight', 'bold');
    app.ddGoal = uidropdown(leftGrid, ...
        'Items', {'入口大厅', '安检区', '候机区', '设备机房', '登机口区域', '出口'}, ...
        'Value', '出口');

    uilabel(leftGrid, 'Text', '算法选择', 'FontWeight', 'bold');
    app.ddAlgo = uidropdown(leftGrid, 'Items', {'A*', 'Dijkstra'}, 'Value', 'A*');

    uilabel(leftGrid, 'Text', '机器人速度', 'FontWeight', 'bold');
    speedGrid = uigridlayout(leftGrid, [1, 2]);
    speedGrid.ColumnWidth = {'1x', 36};
    speedGrid.Padding = [0, 0, 0, 0];
    app.editSpeed = uieditfield(speedGrid, 'numeric', 'Value', 1, 'Limits', [0.1, 10]);
    uilabel(speedGrid, 'Text', 'm/s');

    lblPatrol = uilabel(leftGrid, 'Text', '巡检点（按顺序）', 'FontWeight', 'bold');
    lblPatrol.Layout.Column = [1, 2];

    app.cbP1 = uicheckbox(leftGrid, 'Text', 'P1 安检区', 'Value', true);
    app.cbP1.Layout.Column = [1, 2];
    app.cbP2 = uicheckbox(leftGrid, 'Text', 'P2 候机区', 'Value', true);
    app.cbP2.Layout.Column = [1, 2];
    app.cbP3 = uicheckbox(leftGrid, 'Text', 'P3 设备机房', 'Value', true);
    app.cbP3.Layout.Column = [1, 2];
    app.cbP4 = uicheckbox(leftGrid, 'Text', 'P4 登机口区域', 'Value', true);
    app.cbP4.Layout.Column = [1, 2];

    app.cbObstacle = uicheckbox(leftGrid, 'Text', '是否避障', 'Value', true);
    app.cbObstacle.Layout.Column = [1, 2];
    app.cbDynamic = uicheckbox(leftGrid, 'Text', '是否动态仿真', 'Value', true);
    app.cbDynamic.Layout.Column = [1, 2];

    hintLbl = uilabel(leftGrid, 'Text', '默认顺序：入口→安检→候机→机房→登机口→出口', ...
        'FontSize', 9, 'FontColor', [0.4 0.4 0.4]);
    hintLbl.Layout.Column = [1, 2];

    % ========== 中间地图显示区 ==========
    mapPanel = uipanel(fig, 'Title', '地图显示区', 'FontWeight', 'bold', ...
        'Position', [270, mainBottom, 560, mainHeight], 'FontSize', 12);
    app.mapAxes = uiaxes(mapPanel, 'Position', [10, 10, 540, mainHeight - 40]);
    app.mapAxes.XGrid = 'on';
    app.mapAxes.YGrid = 'on';

    % ========== 右侧运行状态区（GridLayout） ==========
    rightPanel = uipanel(fig, 'Title', '运行状态', 'FontWeight', 'bold', ...
        'Position', [840, mainBottom, 350, mainHeight], 'FontSize', 12);
    rightGrid = uigridlayout(rightPanel, [9, 1]);
    rightGrid.RowHeight = {24, 24, 30, 24, 24, 24, 24, 50, '1x'};
    rightGrid.Padding = [10, 12, 10, 8];
    rightGrid.RowSpacing = 6;

    app.lblAlgo = uilabel(rightGrid, 'Text', '当前算法：--');
    app.lblTarget = uilabel(rightGrid, 'Text', '当前目标点：--');
    app.lblStatus = uilabel(rightGrid, 'Text', '巡检状态：等待规划', ...
        'FontColor', [0 0.4 0.8], 'FontWeight', 'bold');
    app.lblPathLen = uilabel(rightGrid, 'Text', '路径长度：-- m');
    app.lblTime = uilabel(rightGrid, 'Text', '预计巡检时间：-- s');
    app.lblPatrolCount = uilabel(rightGrid, 'Text', '已巡检点数量：0 / 4');
    app.lblRobotPos = uilabel(rightGrid, 'Text', '机器人位置：--');
    app.lblAlarm = uilabel(rightGrid, 'Text', '系统报警信息：无', 'FontColor', [0.6 0 0]);
    uilabel(rightGrid, 'Text', ...
        ['图例：绿色圆=S  品红=P1  青色=P2  黄色=P3' newline ...
         '橙色=P4  红色圆=G  蓝色线=路径  红方块=机器人'], 'FontSize', 9);

    % ========== 底部数据表格 ==========
    tablePanel = uipanel(fig, 'Title', '巡检路径数据记录', 'FontWeight', 'bold', ...
        'Position', [10, 10, figW - 20, 100], 'FontSize', 11);
    app.pathTable = uitable(tablePanel, 'Position', [10, 5, figW - 40, 65], ...
        'ColumnName', {'序号', '起点', '终点', '路径长度(m)', '预计时间(s)', '经过节点数', '状态'}, ...
        'ColumnWidth', {50, 80, 80, 100, 100, 90, 200}, ...
        'Data', cell(0, 7));

    % ========== 底部按钮区 ==========
    btnPanel = uipanel(fig, 'Title', '控制操作', 'FontWeight', 'bold', ...
        'Position', [10, 115, figW - 20, 55], 'FontSize', 11, ...
        'BackgroundColor', [0.92 0.94 0.98]);

    btnY = 8;
    btnW = 105;
    btnH = 30;
    btnGap = 12;
    btnStartX = 15;

    app.btnGenMap = uibutton(btnPanel, 'Text', '生成地图', 'Position', [btnStartX, btnY, btnW, btnH], ...
        'FontSize', 11, 'BackgroundColor', [0.3 0.6 0.9], 'FontColor', 'w');
    app.btnPlan = uibutton(btnPanel, 'Text', '开始规划', 'Position', [btnStartX + (btnW+btnGap)*1, btnY, btnW, btnH], ...
        'FontSize', 11, 'BackgroundColor', [0.2 0.7 0.4], 'FontColor', 'w');
    app.btnSim = uibutton(btnPanel, 'Text', '开始仿真', 'Position', [btnStartX + (btnW+btnGap)*2, btnY, btnW, btnH], ...
        'FontSize', 11, 'BackgroundColor', [0.9 0.6 0.2], 'FontColor', 'w');
    app.btnPause = uibutton(btnPanel, 'Text', '暂停仿真', 'Position', [btnStartX + (btnW+btnGap)*3, btnY, btnW, btnH], ...
        'FontSize', 11);
    app.btnReset = uibutton(btnPanel, 'Text', '复位系统', 'Position', [btnStartX + (btnW+btnGap)*4, btnY, btnW, btnH], ...
        'FontSize', 11);
    app.btnExport = uibutton(btnPanel, 'Text', '导出结果', 'Position', [btnStartX + (btnW+btnGap)*5, btnY, btnW, btnH], ...
        'FontSize', 11, 'BackgroundColor', [0.5 0.5 0.5], 'FontColor', 'w');
    app.btnFigures = uibutton(btnPanel, 'Text', '生成论文配图', 'Position', [btnStartX + (btnW+btnGap)*6 + 20, btnY, 115, btnH], ...
        'FontSize', 11, 'BackgroundColor', [0.6 0.3 0.7], 'FontColor', 'w');

    % 存储 app 到 figure UserData
    fig.UserData = app;

    % ========== 绑定回调 ==========
    app.btnGenMap.ButtonPushedFcn = @(~,~) cbGenMap(fig);
    app.btnPlan.ButtonPushedFcn = @(~,~) cbPlan(fig);
    app.btnSim.ButtonPushedFcn = @(~,~) cbSim(fig);
    app.btnPause.ButtonPushedFcn = @(~,~) cbPause(fig);
    app.btnReset.ButtonPushedFcn = @(~,~) cbReset(fig);
    app.btnExport.ButtonPushedFcn = @(~,~) cbExport(fig);
    app.btnFigures.ButtonPushedFcn = @(~,~) cbGenFigures(fig);

    fig.UserData = app;

    % 启动时自动生成地图
    cbGenMap(fig);
end

%% ===================== 回调函数 =====================

function cbGenMap(fig)
    app = fig.UserData;
    [app.mapGrid, app.regionMap, app.points, app.regionNames] = createTerminalMap();
    drawTerminalMapOnAxes(app.mapAxes, app.mapGrid, app.regionMap, app.points, app.regionNames, [], [], false);
    app.lblStatus.Text = '巡检状态：地图已生成，等待规划';
    app.lblAlarm.Text = '系统报警信息：无';
    app.fullPath = [];
    app.segments = [];
    updatePathTable(app.pathTable, app.segments);
    fig.UserData = app;
end

function cbPlan(fig)
    app = fig.UserData;
    if isempty(app.mapGrid)
        app.lblAlarm.Text = '系统报警信息：请先生成地图';
        fig.UserData = app;
        return;
    end

    app.robotSpeed = app.editSpeed.Value;
    useObstacle = app.cbObstacle.Value;
    algorithm = app.ddAlgo.Value;

    waypoints = buildWaypoints(app);
    if size(waypoints, 1) < 2
        app.lblAlarm.Text = '系统报警信息：巡检点配置无效';
        fig.UserData = app;
        return;
    end

    [fullPath, segments, success, msg] = connect_inspection_path( ...
        app.mapGrid, waypoints, algorithm, useObstacle);

    app.fullPath = fullPath;
    app.segments = segments;
    app.metrics = calc_path_metrics(fullPath, app.robotSpeed, app.gridDist);

    drawTerminalMapOnAxes(app.mapAxes, app.mapGrid, app.regionMap, app.points, ...
        app.regionNames, fullPath, [], true);

    updatePathTable(app.pathTable, segments);

    app.lblAlgo.Text = ['当前算法：' algorithm];
    app.lblTarget.Text = '当前目标点：完整巡检路线';
    if success
        app.lblStatus.Text = '巡检状态：路径规划成功，等待仿真';
        app.lblPathLen.Text = sprintf('路径长度：%.2f m', app.metrics.totalLength);
        app.lblTime.Text = sprintf('预计巡检时间：%.2f s', app.metrics.totalTime);
        app.lblPatrolCount.Text = '已巡检点数量：0 / 4';
        app.lblRobotPos.Text = sprintf('机器人位置：(%d, %d)', app.points.start(1), app.points.start(2));
        app.lblAlarm.Text = '系统报警信息：无';
    else
        app.lblStatus.Text = '巡检状态：路径规划失败';
        app.lblAlarm.Text = ['系统报警信息：' msg];
    end

    % 控制台输出分析结果
    fprintf('\n========== 路径规划结果 ==========\n');
    fprintf('算法: %s\n', algorithm);
    fprintf('规划成功: %d\n', success);
    fprintf('总路径长度: %.2f m\n', app.metrics.totalLength);
    fprintf('总巡检时间: %.2f s\n', app.metrics.totalTime);
    fprintf('总节点数: %d\n', app.metrics.nodeCount);
    for i = 1:numel(segments)
        fprintf('  段%d [%s→%s]: 长度=%.2f m, 时间=%.2f s, 节点=%d\n', ...
            i, segments(i).fromName, segments(i).toName, ...
            segments(i).length, segments(i).time, segments(i).nodeCount);
    end
    fprintf('==================================\n\n');

    fig.UserData = app;
end

function cbSim(fig)
    app = fig.UserData;
    if isempty(app.fullPath)
        app.lblAlarm.Text = '系统报警信息：请先完成路径规划';
        fig.UserData = app;
        return;
    end

    stopSimTimer(app);

    app.simState = struct('frameIdx', 1, 'pauseFlag', false, 'running', true, ...
        'traveledPath', [], 'timer', []);

    drawTerminalMapOnAxes(app.mapAxes, app.mapGrid, app.regionMap, app.points, ...
        app.regionNames, app.fullPath, [], true);
    drawData = app.mapAxes.UserData;
    app.simState.robotMarker = drawData.robotMarker;
    app.simState.traveledLine = plot(app.mapAxes, nan, nan, 'g-', 'LineWidth', 2.5);
    app.simState.traveledPath = app.fullPath(1, :);

    app.lblStatus.Text = '巡检状态：仿真正在进行...';

    if app.cbDynamic.Value
        app.simState.timer = timer('ExecutionMode', 'fixedRate', 'Period', 0.08, ...
            'TimerFcn', @(~,~) simTimerTick(fig));
        start(app.simState.timer);
    else
        % 非动态：直接显示完整路径
        drawTerminalMapOnAxes(app.mapAxes, app.mapGrid, app.regionMap, app.points, ...
            app.regionNames, app.fullPath, app.fullPath, true);
        drawData = app.mapAxes.UserData;
        drawData.robotMarker.XData = app.fullPath(end, 2);
        drawData.robotMarker.YData = app.fullPath(end, 1);
        app.lblStatus.Text = '巡检状态：巡检完成（静态显示）';
        app.lblPatrolCount.Text = '已巡检点数量：4 / 4';
        app.lblRobotPos.Text = sprintf('机器人位置：(%d, %d)', app.fullPath(end, 1), app.fullPath(end, 2));
    end

    fig.UserData = app;
end

function simTimerTick(fig)
    if ~isvalid(fig)
        return;
    end
    app = fig.UserData;
    if ~app.simState.running || app.simState.pauseFlag
        return;
    end

    idx = app.simState.frameIdx;
    if idx > size(app.fullPath, 1)
        stopSimTimer(app);
        app.lblStatus.Text = '巡检状态：巡检完成';
        app.lblPatrolCount.Text = '已巡检点数量：4 / 4';
        app.simState.running = false;
        fig.UserData = app;
        return;
    end

    currPt = app.fullPath(idx, :);
    app.simState.traveledPath = [app.simState.traveledPath; currPt]; %#ok<AGROW>

    if isvalid(app.simState.robotMarker)
        app.simState.robotMarker.XData = currPt(2);
        app.simState.robotMarker.YData = currPt(1);
    end
    if isvalid(app.simState.traveledLine) && size(app.simState.traveledPath, 1) >= 2
        app.simState.traveledLine.XData = app.simState.traveledPath(:, 2);
        app.simState.traveledLine.YData = app.simState.traveledPath(:, 1);
    end

    statusText = getSimStatus(currPt, app.points);
    app.lblStatus.Text = ['巡检状态：' statusText];
    app.lblRobotPos.Text = sprintf('机器人位置：(%d, %d)', currPt(1), currPt(2));
    app.lblPatrolCount.Text = sprintf('已巡检点数量：%d / 4', countPatrolled(currPt, app.points));

    app.simState.frameIdx = idx + 1;
    fig.UserData = app;
    drawnow limitrate;
end

function cbPause(fig)
    app = fig.UserData;
    app.simState.pauseFlag = ~app.simState.pauseFlag;
    if app.simState.pauseFlag
        app.lblStatus.Text = '巡检状态：仿真已暂停';
        app.btnPause.Text = '继续仿真';
    else
        app.lblStatus.Text = '巡检状态：仿真正在进行...';
        app.btnPause.Text = '暂停仿真';
    end
    fig.UserData = app;
end

function cbReset(fig)
    app = fig.UserData;
    stopSimTimer(app);
    app.fullPath = [];
    app.segments = [];
    app.simState = struct('frameIdx', 1, 'pauseFlag', false, 'running', false, ...
        'traveledPath', [], 'timer', []);
    app.metrics = struct('totalLength', 0, 'totalTime', 0, 'nodeCount', 0);

    if ~isempty(app.mapGrid)
        drawTerminalMapOnAxes(app.mapAxes, app.mapGrid, app.regionMap, app.points, ...
            app.regionNames, [], [], false);
    end
    updatePathTable(app.pathTable, []);
    app.lblAlgo.Text = '当前算法：--';
    app.lblTarget.Text = '当前目标点：--';
    app.lblStatus.Text = '巡检状态：系统已复位';
    app.lblPathLen.Text = '路径长度：-- m';
    app.lblTime.Text = '预计巡检时间：-- s';
    app.lblPatrolCount.Text = '已巡检点数量：0 / 4';
    app.lblRobotPos.Text = '机器人位置：--';
    app.lblAlarm.Text = '系统报警信息：无';
    app.btnPause.Text = '暂停仿真';
    fig.UserData = app;
end

function cbExport(fig)
    app = fig.UserData;
    if isempty(app.segments)
        app.lblAlarm.Text = '系统报警信息：无数据可导出，请先规划路径';
        fig.UserData = app;
        return;
    end

    exportDir = fullfile(fileparts(mfilename('fullpath')), 'results');
    export_inspection_results(app.segments, app.fullPath, app.metrics, exportDir);

    % 导出当前地图截图
    exportFile = fullfile(exportDir, ['map_screenshot_' datestr(now, 'yyyymmdd_HHMMSS') '.png']);
    exportgraphics(app.mapAxes, exportFile, 'Resolution', 300);

    app.lblAlarm.Text = ['系统报警信息：结果已导出至 ' exportDir];
    fig.UserData = app;
    uialert(fig, ['导出完成！' newline exportDir], '导出成功', 'Icon', 'success');
end

function cbGenFigures(fig)
    generate_thesis_figures();
    app = fig.UserData;
    app.lblAlarm.Text = '系统报警信息：论文配图已生成至 figures 文件夹';
    fig.UserData = app;
    uialert(fig, '论文配图已生成至 figures 文件夹', '配图生成', 'Icon', 'info');
end

%% ===================== 辅助函数 =====================

function waypoints = buildWaypoints(app)
    nameToCoord = containers.Map( ...
        {'入口大厅', '安检区', '候机区', '设备机房', '登机口区域', '出口'}, ...
        {app.points.start, app.points.p1, app.points.p2, app.points.p3, app.points.p4, app.points.goal});

    wpList = {app.ddStart.Value};

    if app.cbP1.Value, wpList{end+1} = '安检区'; end %#ok<AGROW>
    if app.cbP2.Value, wpList{end+1} = '候机区'; end %#ok<AGROW>
    if app.cbP3.Value, wpList{end+1} = '设备机房'; end %#ok<AGROW>
    if app.cbP4.Value, wpList{end+1} = '登机口区域'; end %#ok<AGROW>

    wpList{end+1} = app.ddGoal.Value; %#ok<AGROW>

    waypoints = zeros(numel(wpList), 2);
    for i = 1:numel(wpList)
        waypoints(i, :) = nameToCoord(wpList{i});
    end
end

function stopSimTimer(app)
    if isfield(app.simState, 'timer') && ~isempty(app.simState.timer) && isvalid(app.simState.timer)
        stop(app.simState.timer);
        delete(app.simState.timer);
    end
end

function statusText = getSimStatus(currPt, points)
    wpNames = {'入口大厅', '安检区', '候机区', '设备机房', '登机口区域', '出口'};
    wpCoords = [points.start; points.p1; points.p2; points.p3; points.p4; points.goal];
    for i = size(wpCoords, 1):-1:2
        if currPt(1) == wpCoords(i, 1) && currPt(2) == wpCoords(i, 2)
            if i < size(wpCoords, 1)
                statusText = ['已到达' wpNames{i} '，正在前往' wpNames{i+1}];
            else
                statusText = '巡检完成';
            end
            return;
        end
    end
    [~, nearest] = min(sum(abs(wpCoords(2:end,:) - currPt), 2));
    statusText = ['正在前往' wpNames{nearest+1}];
end

function n = countPatrolled(currPt, points)
    wpCoords = [points.p1; points.p2; points.p3; points.p4];
    n = 0;
    for i = 1:4
        if manhattanDist(currPt, wpCoords(i, :)) <= 2
            n = n + 1;
        end
    end
end

function d = manhattanDist(p1, p2)
    d = abs(p1(1) - p2(1)) + abs(p1(2) - p2(2));
end
