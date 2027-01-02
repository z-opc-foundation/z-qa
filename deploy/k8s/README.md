# z-qa k8s 部署资产

本目录只提供可复现的部署清单：**不代跑、不改生产集群**。镜像构建后按 lead 仓 `006_部署方案/012_镜像供给纪律.md` 导入目标节点 containerd，并经 z-ops 通道发布。

当前清单镜像 tag 为 `z-qa:20270102-5864bb1e32`（以下单时的 main sha 生成）；在构建镜像后按最终 main sha 更新 tag 再导入，清单与节点 containerd 标签必须逐字一致。

## 端口（NodePort → 容器）

- `http`: `32106 -> 8080`

## 需预先创建的 Secret（只列 key 名，不含明文值）

- `z-qa-db`: `host, port, database, username, password`

## 备注

- 构建上下文 `z-qa/`；容器端口 8080。
