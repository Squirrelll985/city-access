function path = optimize_grid_path(path, mapGrid)
%OPTIMIZE_GRID_PATH 优化栅格路径：贪心捷径合并，保证长度最短
%   在保持四邻域最短路径长度不变的前提下，减少冗余拐点

    if isempty(path) || size(path, 1) <= 2
        return;
    end

    path = remove_duplicate_points(path);

    % 贪心捷径：从当前点跳至最远可达点（A*距离=曼哈顿距离）
    optimized = path(1, :);
    i = 1;
    n = size(path, 1);

    while i < n
        bestJ = i + 1;
        for j = n:-1:(i + 2)
            if is_shortest_manhattan_path(mapGrid, path(i, :), path(j, :))
                bestJ = j;
                break;
            end
        end
        optimized = [optimized; path(bestJ, :)]; %#ok<AGROW>
        i = bestJ;
    end

    path = optimized;
end

function path = remove_duplicate_points(path)
    if size(path, 1) <= 1
        return;
    end
    keep = true(size(path, 1), 1);
    for k = 2:size(path, 1)
        if path(k, 1) == path(k-1, 1) && path(k, 2) == path(k-1, 2)
            keep(k) = false;
        end
    end
    path = path(keep, :);
end

function ok = is_shortest_manhattan_path(mapGrid, p1, p2)
    manhattan = abs(p1(1) - p2(1)) + abs(p1(2) - p2(2));
    if manhattan == 0
        ok = true;
        return;
    end
    [sp, success, ~] = astar_path_plan(mapGrid, p1, p2, true);
    if ~success
        ok = false;
        return;
    end
    metrics = calc_path_metrics(sp);
    ok = abs(metrics.totalLength - manhattan) < 1e-9;
end
