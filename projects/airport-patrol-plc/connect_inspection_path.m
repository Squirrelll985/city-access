function [fullPath, segments, success, msg] = connect_inspection_path(mapGrid, waypoints, algorithm, useObstacle)
%CONNECT_INSPECTION_PATH 分段路径规划并拼接完整巡检路线
%   waypoints: K×2 途经点序列 [行, 列]
%   algorithm: 'A*' 或 'Dijkstra'
%   fullPath: 完整路径节点
%   segments: 各段路径信息结构体数组

    if nargin < 4
        useObstacle = true;
    end

    fullPath = [];
    segments = struct('fromName', {}, 'toName', {}, 'fromPt', {}, 'toPt', {}, ...
        'path', {}, 'length', {}, 'time', {}, 'nodeCount', {}, 'status', {});
    success = true;
    msg = '';

    wpNames = {'起点', 'P1', 'P2', 'P3', 'P4', '终点'};
    if size(waypoints, 1) < 2
        success = false;
        msg = '途经点数量不足';
        return;
    end

    for i = 1:size(waypoints, 1) - 1
        startPt = waypoints(i, :);
        goalPt = waypoints(i + 1, :);

        if strcmpi(algorithm, 'A*')
            [segPath, segOk, segInfo] = astar_path_plan(mapGrid, startPt, goalPt, useObstacle);
        else
            [segPath, segOk, segInfo] = dijkstra_path_plan(mapGrid, startPt, goalPt, useObstacle);
        end

        seg = struct();
        seg.fromName = wpNames{min(i, numel(wpNames))};
        seg.toName = wpNames{min(i + 1, numel(wpNames))};
        seg.fromPt = startPt;
        seg.toPt = goalPt;
        if ~segOk
            success = false;
            msg = sprintf('第%d段路径规划失败: %s', i, segInfo.message);
            return;
        end

        % 路径优化：去除冗余拐点，再展开为逐步路径，保证长度最优
        segKeyPath = optimize_grid_path(segPath, mapGrid);
        [segSteps, stepOk, stepInfo] = build_full_path_steps(mapGrid, segKeyPath);
        if ~stepOk
            success = false;
            msg = sprintf('第%d段路径展开失败: %s', i, stepInfo.message);
            return;
        end

        metrics = calc_path_metrics(segSteps);
        seg.path = segSteps;
        seg.length = metrics.totalLength;
        seg.time = metrics.totalTime;
        seg.nodeCount = metrics.nodeCount;
        seg.status = segInfo.message;
        segments(end + 1) = seg; %#ok<AGROW>

        if isempty(fullPath)
            fullPath = segSteps;
        else
            fullPath = [fullPath; segSteps(2:end, :)]; %#ok<AGROW>
        end
    end

    msg = sprintf('完整巡检路径规划成功（%s最优路径）', algorithm);
end
