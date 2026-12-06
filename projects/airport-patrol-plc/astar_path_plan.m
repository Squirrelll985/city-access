function [path, success, info] = astar_path_plan(mapGrid, startPt, goalPt, useObstacle)
%ASTAR_PATH_PLAN A*路径规划算法（四邻域，曼哈顿启发）
%   path: N×2 路径节点 [行, 列]
%   success: 是否找到路径
%   info: 算法统计信息

    if nargin < 4
        useObstacle = true;
    end

    [nRows, nCols] = size(mapGrid);
    startPt = round(startPt(:)');
    goalPt = round(goalPt(:)');

    if ~isValidNode(startPt, nRows, nCols) || ~isValidNode(goalPt, nRows, nCols)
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

    % 方向：上、下、左、右
    dirs = [-1, 0; 1, 0; 0, -1; 0, 1];
    moveCost = 1;

    startIdx = sub2ind([nRows, nCols], startPt(1), startPt(2));
    goalIdx = sub2ind([nRows, nCols], goalPt(1), goalPt(2));

    gScore = inf(nRows, nCols);
    fScore = inf(nRows, nCols);
    cameFrom = zeros(nRows, nCols, 'int32');

    gScore(startPt(1), startPt(2)) = 0;
    fScore(startPt(1), startPt(2)) = manhattanDist(startPt, goalPt);

    openList = startIdx;
    inOpen = false(nRows, nCols);
    inOpen(startPt(1), startPt(2)) = true;
    closed = false(nRows, nCols);
    nodesExpanded = 0;

    success = false;

    while ~isempty(openList)
        openScores = fScore(openList);
        minF = min(openScores);
        candidates = find(openScores <= minF + 1e-12);
        if numel(candidates) == 1
            minPos = candidates;
        else
            hVals = zeros(numel(candidates), 1);
            for k = 1:numel(candidates)
                [tr, tc] = ind2sub([nRows, nCols], openList(candidates(k)));
                hVals(k) = manhattanDist([tr, tc], goalPt);
            end
            [~, bestK] = min(hVals);
            minPos = candidates(bestK);
        end
        currentIdx = openList(minPos);
        [cr, cc] = ind2sub([nRows, nCols], currentIdx);

        if currentIdx == goalIdx
            success = true;
            break;
        end

        openList(minPos) = [];
        inOpen(cr, cc) = false;
        closed(cr, cc) = true;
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
            if closed(nr, nc)
                continue;
            end

            tentativeG = gScore(cr, cc) + moveCost;
            if tentativeG < gScore(nr, nc)
                cameFrom(nr, nc) = currentIdx;
                gScore(nr, nc) = tentativeG;
                fScore(nr, nc) = tentativeG + manhattanDist([nr, nc], goalPt);
                if ~inOpen(nr, nc)
                    openList(end + 1) = sub2ind([nRows, nCols], nr, nc); %#ok<AGROW>
                    inOpen(nr, nc) = true;
                end
            end
        end
    end

    if success
        path = reconstructPath(cameFrom, startIdx, goalIdx, nRows, nCols);
        info = struct('message', '路径规划成功', 'nodesExpanded', nodesExpanded, ...
            'pathLength', size(path, 1) - 1, 'algorithm', 'A*');
    else
        path = [];
        info = struct('message', '未找到可行路径', 'nodesExpanded', nodesExpanded, ...
            'pathLength', 0, 'algorithm', 'A*');
    end
end

function d = manhattanDist(p1, p2)
    d = abs(p1(1) - p2(1)) + abs(p1(2) - p2(2));
end

function valid = isValidNode(pt, nRows, nCols)
    valid = pt(1) >= 1 && pt(1) <= nRows && pt(2) >= 1 && pt(2) <= nCols;
end

function path = reconstructPath(cameFrom, startIdx, goalIdx, nRows, nCols)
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
