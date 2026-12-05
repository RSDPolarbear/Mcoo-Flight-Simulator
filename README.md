# Mcoo Flight Simulator - Server

Minecraft **26.2 / Fabric** 服务端伴生模组。

这是 server 分支，只包含服务端内容。客户端在默认 main 分支。

## 结构

`	ext
server/
  source/
  releases/
`

## 作用

- 向安装客户端模组的玩家下发统一导航数据
- 可选下发地形瓦片
- 未安装客户端模组的玩家不会收到自定义数据包

## 安装

`	ext
server/releases/<version>/elytra-flight-simulator-server-<version>+mc26.2.jar
`

客户端模组不会打进服务端 jar。

## 构建

`	ext
cd server/source
gradle build
`

## 许可

见根目录 LICENSE 和 NOTICE.md。
