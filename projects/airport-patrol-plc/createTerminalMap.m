function [mapGrid, regionMap, points, regionNames] = createTerminalMap()
%CREATETERMINALMAP 构建机场航站楼30×30二维栅格地图
%   mapGrid: 0=可通行, 1=障碍
%   regionMap: 区域编号矩阵
%   points: 起点、终点、巡检点坐标结构体
%   regionNames: 区域名称元胞数组

    mapSize = 30;
    mapGrid = zeros(mapSize, mapSize);
    regionMap = zeros(mapSize, mapSize);

    % 外边界墙体
    mapGrid(1, :) = 1;
    mapGrid(end, :) = 1;
    mapGrid(:, 1) = 1;
    mapGrid(:, end) = 1;

    % ---------- 内部障碍（保留主要墙体，确保通道连通） ----------

    % 登机口前方横向隔断（中央留通道 col 14-16）
    mapGrid(8, 4:13) = 1;
    mapGrid(8, 17:26) = 1;

    % 安检区北向隔断（留通道 col 5-9）
    mapGrid(17, 3:4) = 1;
    mapGrid(17, 10:12) = 1;

    % 设备机房外墙（西侧留入口 col 21, row 10-12）
    mapGrid(6:9, 22:27) = 1;
    mapGrid(13:16, 22:27) = 1;
    mapGrid(6:16, 27) = 1;
    mapGrid(10:12, 26) = 1;  % 机房内部设备
    mapGrid(6, 22:27) = 1;
    mapGrid(16, 22:27) = 1;

    % 商业服务区局部设备
    mapGrid(19:21, 19:21) = 1;
    mapGrid(19:21, 23:24) = 1;

    % 行李提取区设备
    mapGrid(25:27, 22:25) = 1;

    % 确保关键通道畅通
    mapGrid(9:28, 14) = 0;   % 中央纵向主通道
    mapGrid(12, 10:21) = 0;  % 候机区至机房横向通道
    mapGrid(10:12, 21) = 0;  % 机房西向入口
    mapGrid(8, 14:16) = 0;   % 登机口中央通道
    mapGrid(17, 5:9) = 0;    % 安检通道

    % ---------- 区域编号标注 ----------
    regionNames = {'入口大厅', '安检区', '候机区', '登机口A', '登机口B', ...
        '登机口C', '设备机房', '消防通道', '商业服务区', '行李提取区', '出口'};

    regionMap(24:28, 3:10) = 1;    % 入口大厅
    regionMap(18:23, 3:10) = 2;    % 安检区
    regionMap(9:16, 4:20) = 3;    % 候机区
    regionMap(3:7, 4:11) = 4;     % 登机口A
    regionMap(3:7, 12:18) = 5;    % 登机口B
    regionMap(3:7, 19:26) = 6;    % 登机口C
    regionMap(7:16, 22:26) = 7;   % 设备机房
    regionMap(9:28, 13:15) = 8;   % 消防通道
    regionMap(18:23, 16:24) = 9;  % 商业服务区
    regionMap(24:28, 21:26) = 10; % 行李提取区
    regionMap(25:28, 12:16) = 11; % 出口

    % ---------- 关键点坐标 [行, 列] ----------
    points.start = [27, 6];    % S 入口大厅
    points.p1 = [20, 6];       % P1 安检区
    points.p2 = [12, 10];      % P2 候机区
    points.p3 = [11, 24];      % P3 设备机房
    points.p4 = [5, 15];       % P4 登机口区域
    points.goal = [27, 14];    % G 出口

    points.labels = {'S', 'P1', 'P2', 'P3', 'P4', 'G'};
    points.names = {'入口大厅', '安检区', '候机区', '设备机房', '登机口区域', '出口'};
    points.coords = [points.start; points.p1; points.p2; points.p3; points.p4; points.goal];

    % 确保关键点可通行
    keyPts = points.coords;
    for k = 1:size(keyPts, 1)
        mapGrid(keyPts(k, 1), keyPts(k, 2)) = 0;
    end
end
