function [path, success, info] = dijkstra_path_plan(mapGrid, startPt, goalPt, useObstacle)
%DIJKSTRA_PATH_PLAN Dijkstra最短路径规划算法（四邻域）
%   path: N×2 路径节点 [行, 列]
%   success: 是否找到路径
%   info: 算法统计信息

    if nargin < 4
        useObstacle = true;
    end

    [nRows, nCols] = size(mapGrid);
    startPt = round(startPt(:)');
    goalPt = round(goalPt(:)');

    if startPt(1) < 1 || startPt(1) > nRows || startPt(2) < 1 || startPt(2) > nCols || ...
            goalPt(1) < 1 || goalPt(1) > nRows || goalPt(2) < 1 || goalPt(2) > nCols
        path = [];
        success = false;
        info = struct('message', '起点或终点超出地图范围', 'nodesExpanded', 0);
        return;
    end

    if useObstacle && (mapGrid(startPt(1), startPt(2)) == 1 || mapGrid(goalPt(1), goalPt(2)) == 1)
        path = [];
        success = false;
        info = struct('message', '起点或终点位于障碍区域', 'nodesExpanded', 0);
        return;
    end

    dirs = [-1, 0; 1, 0; 0, -1; 0, 1];
    moveCost = 1;

    dist = inf(nRows, nCols);
    visited = false(nRows, nCols);
    cameFrom = zeros(nRows, nCols, 'int32');

    dist(startPt(1), startPt(2)) = 0;
    nodesExpanded = 0;

    while true
        tempDist = dist;
        tempDist(visited) = inf;
        [minVal, minIdx] = min(tempDist(:));
        if isinf(minVal)
            break;
        end
        [cr, cc] = ind2sub([nRows, nCols], minIdx);
        if cr == goalPt(1) && cc == goalPt(2)
            break;
        end
        visited(cr, cc) = true;
        nodesExpanded = nodesExpanded + 1;

        for d = 1:4
            nr = cr + dirs(d, 1);
            nc = cc + dirs(d, 2);
            if nr < 1 || nr > nRows || nc < 1 || nc > nCols
                continue;
            end
            if useObstacle && mapGrid(nr, nc) == 1
                continue;
            end
            if visited(nr, nc)
                continue;
            end
            alt = dist(cr, cc) + moveCost;
            if alt < dist(nr, nc)
                dist(nr, nc) = alt;
                cameFrom(nr, nc) = sub2ind([nRows, nCols], cr, cc);
            end
        end
    end

    if dist(goalPt(1), goalPt(2)) < inf
        success = true;
        startIdx = sub2ind([nRows, nCols], startPt(1), startPt(2));
        goalIdx = sub2ind([nRows, nCols], goalPt(1), goalPt(2));
        path = reconstructPathD(cameFrom, startIdx, goalIdx, nRows, nCols);
        info = struct('message', '路径规划成功', 'nodesExpanded', nodesExpanded, ...
            'pathLength', size(path, 1) - 1, 'algorithm', 'Dijkstra');
    else
        path = [];
        success = false;
        info = struct('message', '未找到可行路径', 'nodesExpanded', nodesExpanded, ...
            'pathLength', 0, 'algorithm', 'Dijkstra');
    end
end

function path = reconstructPathD(cameFrom, startIdx, goalIdx, nRows, nCols)
    curr = goalIdx;
    revPath = curr;
    while curr ~= startIdx
        [r, c] = ind2sub([nRows, nCols], curr);
        curr = cameFrom(r, c);
        if curr == 0
            path = [];
            return;
        end
        revPath = [curr; revPath]; %#ok<AGROW>
    end
    path = zeros(numel(revPath), 2);
    for i = 1:numel(revPath)
        [path(i, 1), path(i, 2)] = ind2sub([nRows, nCols], revPath(i));
    end
end
