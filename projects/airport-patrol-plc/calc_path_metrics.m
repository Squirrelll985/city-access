function metrics = calc_path_metrics(path, robotSpeed, gridDist)
%CALC_PATH_METRICS 计算路径长度、巡检时间与节点数量
%   robotSpeed: 机器人速度 (m/s)，默认 1
%   gridDist: 单格距离 (m)，默认 1

    if nargin < 2 || isempty(robotSpeed)
        robotSpeed = 1;
    end
    if nargin < 3 || isempty(gridDist)
        gridDist = 1;
    end

    metrics = struct();
    metrics.robotSpeed = robotSpeed;
    metrics.gridDist = gridDist;

    if isempty(path) || size(path, 1) < 2
        metrics.totalLength = 0;
        metrics.totalTime = 0;
        metrics.nodeCount = 0;
        return;
    end

    segLen = 0;
    for i = 1:size(path, 1) - 1
        dr = abs(path(i + 1, 1) - path(i, 1));
        dc = abs(path(i + 1, 2) - path(i, 2));
        segLen = segLen + (dr + dc) * gridDist;
    end

    metrics.totalLength = segLen;
    metrics.totalTime = segLen / robotSpeed;
    metrics.nodeCount = size(path, 1);
end
