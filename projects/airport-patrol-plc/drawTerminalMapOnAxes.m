function drawTerminalMapOnAxes(ax, mapGrid, regionMap, points, regionNames, fullPath, traveledPath, showPath)
%DRAWTERMINALMAPONAXES 在坐标轴上绘制航站楼栅格地图
    if nargin < 8
        showPath = true;
    end
    if nargin < 7
        traveledPath = [];
    end
    if nargin < 6
        fullPath = [];
    end

    cla(ax);
    hold(ax, 'on');

    [nRows, nCols] = size(mapGrid);

    % 绘制区域底色
    regionColors = [
        0.85 0.92 1.00;  % 1 入口大厅
        0.90 0.85 1.00;  % 2 安检区
        0.85 1.00 0.90;  % 3 候机区
        1.00 0.90 0.85;  % 4 登机口A
        1.00 0.85 0.90;  % 5 登机口B
        0.95 0.90 0.80;  % 6 登机口C
        0.80 0.85 0.95;  % 7 设备机房
        1.00 1.00 0.80;  % 8 消防通道
        1.00 0.95 0.85;  % 9 商业服务区
        0.90 0.90 0.95;  % 10 行李提取区
        0.85 1.00 1.00;  % 11 出口
    ];

    img = ones(nRows, nCols, 3) * 0.95;
    for r = 1:11
        mask = regionMap == r;
        for c = 1:3
            ch = img(:, :, c);
            ch(mask) = regionColors(r, c);
            img(:, :, c) = ch;
        end
    end

    % 障碍区域
    obsMask = mapGrid == 1;
    for c = 1:3
        ch = img(:, :, c);
        ch(obsMask) = 0.25;
        img(:, :, c) = ch;
    end

    image(ax, 'CData', img, 'XData', [0.5, nCols + 0.5], 'YData', [0.5, nRows + 0.5]);

    % 栅格线
    for k = 0.5:1:nCols + 0.5
        plot(ax, [k, k], [0.5, nRows + 0.5], 'Color', [0.7 0.7 0.7], 'LineWidth', 0.3);
    end
    for k = 0.5:1:nRows + 0.5
        plot(ax, [0.5, nCols + 0.5], [k, k], 'Color', [0.7 0.7 0.7], 'LineWidth', 0.3);
    end

    % 规划路径
    pathLine = [];
    traveledLine = [];
    robotMarker = [];
    if showPath && ~isempty(fullPath) && size(fullPath, 1) >= 2
        pathLine = plot(ax, fullPath(:, 2), fullPath(:, 1), 'b-', 'LineWidth', 2.5, ...
            'Color', [0.1 0.3 0.85]);
    end
    if ~isempty(traveledPath) && size(traveledPath, 1) >= 2
        traveledLine = plot(ax, traveledPath(:, 2), traveledPath(:, 1), 'g-', 'LineWidth', 2);
    end

    % 关键点
    ptCoords = points.coords;
    ptLabels = points.labels;
    ptColors = {'g', 'm', 'c', 'y', [1 0.5 0], 'r'};
    for i = 1:size(ptCoords, 1)
        plot(ax, ptCoords(i, 2), ptCoords(i, 1), 'o', ...
            'MarkerSize', 12, 'MarkerFaceColor', ptColors{i}, 'MarkerEdgeColor', 'k', 'LineWidth', 1.5);
        text(ax, ptCoords(i, 2) + 0.3, ptCoords(i, 1), ptLabels{i}, ...
            'FontSize', 9, 'FontWeight', 'bold', 'Color', 'k');
    end

    robotMarker = plot(ax, ptCoords(1, 2), ptCoords(1, 1), 's', ...
        'MarkerSize', 14, 'MarkerFaceColor', [1 0.2 0.2], 'MarkerEdgeColor', 'k', 'LineWidth', 2);

    % 区域文字标注
    regionCenters = {
        [27, 6], '入口大厅';
        [20, 6], '安检区';
        [12, 12], '候机区';
        [5, 7], '登机口A';
        [5, 15], '登机口B';
        [5, 22], '登机口C';
        [10, 24], '设备机房';
        [18, 14], '消防通道';
        [20, 20], '服务区';
        [26, 24], '行李区';
        [27, 14], '出口';
    };
    for i = 1:size(regionCenters, 1)
        rc = regionCenters{i, 1};
        text(ax, rc(2), rc(1), regionCenters{i, 2}, ...
            'FontSize', 7, 'Color', [0.3 0.3 0.3], 'HorizontalAlignment', 'center');
    end

    set(ax, 'YDir', 'reverse', 'XTick', 1:nCols, 'YTick', 1:nRows, ...
        'FontSize', 8, 'Box', 'on');
    xlabel(ax, '列 (Col)');
    ylabel(ax, '行 (Row)');
    title(ax, '机场航站楼二维栅格地图');
    axis(ax, [0.5, nCols + 0.5, 0.5, nRows + 0.5]);
    hold(ax, 'off');

    drawData = struct('pathLine', pathLine, 'traveledLine', traveledLine, 'robotMarker', robotMarker);
    ax.UserData = drawData;
end
