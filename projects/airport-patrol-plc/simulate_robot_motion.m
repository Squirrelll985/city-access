function simState = simulate_robot_motion(ax, fullPath, segments, points, simParams, statusLabel, posLabel, simState)
%SIMULATE_ROBOT_MOTION 巡检机器人沿规划路径动态运动仿真
%   simState: 仿真状态结构体，含 pauseFlag、frameIdx、timer 等

    if nargin < 7 || isempty(simState)
        simState = struct('frameIdx', 1, 'pauseFlag', false, 'running', true, ...
            'patrolIdx', 1, 'traveledPath', []);
    end

    if ~simState.running || simState.pauseFlag
        return;
    end

    if simState.frameIdx > size(fullPath, 1)
        simState.running = false;
        statusLabel.Text = '巡检状态：巡检完成';
        posLabel.Text = sprintf('机器人位置：(%d, %d)', fullPath(end, 1), fullPath(end, 2));
        return;
    end

    currPt = fullPath(simState.frameIdx, :);
    simState.traveledPath = [simState.traveledPath; currPt]; %#ok<AGROW>

    % 更新机器人标记
    if isfield(simState, 'robotMarker') && isvalid(simState.robotMarker)
        simState.robotMarker.XData = currPt(2);
        simState.robotMarker.YData = currPt(1);
    end

    % 更新已走路径
    if isfield(simState, 'traveledLine') && isvalid(simState.traveledLine) && size(simState.traveledPath, 1) >= 2
        simState.traveledLine.XData = simState.traveledPath(:, 2);
        simState.traveledLine.YData = simState.traveledPath(:, 1);
    end

    % 更新巡检状态文字
    statusText = getPatrolStatus(currPt, segments, points);
    statusLabel.Text = ['巡检状态：' statusText];
    posLabel.Text = sprintf('机器人位置：(%d, %d)', currPt(1), currPt(2));

    simState.frameIdx = simState.frameIdx + 1;
    drawnow limitrate;
end

function statusText = getPatrolStatus(currPt, segments, points)
    wpNames = {'入口大厅', '安检区', '候机区', '设备机房', '登机口区域', '出口'};
    wpCoords = [points.start; points.p1; points.p2; points.p3; points.p4; points.goal];

    minDist = inf;
    targetIdx = 1;
    for i = 2:size(wpCoords, 1)
        d = abs(currPt(1) - wpCoords(i, 1)) + abs(currPt(2) - wpCoords(i, 2));
        if d < minDist
            minDist = d;
            targetIdx = i;
        end
    end

    if minDist <= 1 && targetIdx < size(wpCoords, 1)
        statusText = ['已到达' wpNames{targetIdx} '，正在前往' wpNames{targetIdx + 1}];
    elseif targetIdx == size(wpCoords, 1)
        statusText = '巡检完成';
    else
        statusText = ['正在前往' wpNames{targetIdx}];
    end
end
