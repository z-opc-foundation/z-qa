import React, {useEffect, useMemo, useState} from 'react';
import {Button, Card, Form, Input, InputNumber, message, Modal, Popconfirm, Select, Space, Switch, Table, Tag, Tooltip} from 'antd';
import {EmptyState} from '@yuku123/z-frontend-common/ui';
import {HistoryOutlined, PlayCircleOutlined, PlusOutlined, ReloadOutlined, ThunderboltOutlined} from '@ant-design/icons';
import {loadApi} from '../services/api';

/**
 * 压测管理 — 场景 CRUD / 启停 / 触发运行 / 运行记录与指标.
 * 路径: /z-qa/load
 */
const LoadTest: React.FC = () => {
    const [tests, setTests] = useState<any[]>([]);
    const [loading, setLoading] = useState(false);
    const [keyword, setKeyword] = useState('');
    const [modalOpen, setModalOpen] = useState(false);
    const [editing, setEditing] = useState<any>(null);
    const [form] = Form.useForm();

    const [runsOpen, setRunsOpen] = useState(false);
    const [runsTest, setRunsTest] = useState<any>(null);
    const [runs, setRuns] = useState<any[]>([]);
    const [runsLoading, setRunsLoading] = useState(false);

    const load = async () => {
        setLoading(true);
        try {
            const res = await loadApi.list();
            setTests(res?.content || []);
        } finally {
            setLoading(false);
        }
    };

    const loadRuns = async (testId: number, silent = false) => {
        if (!silent) setRunsLoading(true);
        try {
            const res = await loadApi.runs(testId, 50);
            setRuns(res?.content || []);
        } finally {
            if (!silent) setRunsLoading(false);
        }
    };

    useEffect(() => {
        load();
    }, []);

    useEffect(() => {
        if (!runsOpen || !runsTest) return;
        loadRuns(runsTest.id);
        const timer = setInterval(() => loadRuns(runsTest.id, true), 2000);
        return () => clearInterval(timer);
    }, [runsOpen, runsTest?.id]);

    const filtered = useMemo(() => {
        const kw = keyword.trim().toLowerCase();
        if (!kw) return tests;
        return tests.filter((t) => [t.code, t.name, t.target_url, t.owner]
            .some((v) => v && String(v).toLowerCase().includes(kw)));
    }, [tests, keyword]);

    const handleAdd = () => {
        setEditing(null);
        form.resetFields();
        form.setFieldsValue({
            method: 'GET',
            concurrency: 10,
            duration_sec: 10,
            ramp_sec: 0,
            timeout_ms: 5000,
            max_error_rate_percent: 1.0,
            enabled: 1,
        });
        setModalOpen(true);
    };

    const handleEdit = (t: any) => {
        setEditing(t);
        form.setFieldsValue(t);
        setModalOpen(true);
    };

    const handleSave = async () => {
        try {
            const v = await form.validateFields();
            const payload = {...v, id: editing?.id};
            const res: any = editing ? await loadApi.update(payload) : await loadApi.add(payload);
            if (res && res.success === false) {
                message.error('保存失败: ' + (res.msg || '参数校验未通过'));
                return;
            }
            message.success(editing ? '更新成功' : '新增成功');
            setModalOpen(false);
            load();
        } catch (e: any) {
            if (e?.errorFields) return;
            message.error('保存失败: ' + (e?.message || e));
        }
    };

    const handleDelete = async (id: number) => {
        try {
            await loadApi.remove(id);
            message.success('删除成功');
            load();
        } catch (e: any) {
            message.error('删除失败: ' + (e?.message || e));
        }
    };

    const handleRun = async (t: any) => {
        try {
            const res: any = await loadApi.run(t.id, 'console');
            if (res && res.success === false) {
                message.error('触发失败: ' + (res.msg || ''));
                return;
            }
            message.success('已触发压测，正在异步执行');
            setRunsTest(t);
            setRunsOpen(true);
        } catch (e: any) {
            message.error('触发失败: ' + (e?.message || e));
        }
    };

    const handleAbort = async (runId: number) => {
        try {
            await loadApi.abortRun(runId);
            message.success('已请求中止');
            if (runsTest) loadRuns(runsTest.id, true);
        } catch (e: any) {
            message.error('中止失败: ' + (e?.message || e));
        }
    };

    const statusColors: Record<string, string> = {
        running: 'processing', success: 'success', failed: 'error', cancelled: 'warning',
    };

    const fmtPct = (v: any) => (v === null || v === undefined ? '-' : `${Number(v).toFixed(2)}%`);
    const fmtMs = (v: any) => (v === null || v === undefined ? '-' : `${v}ms`);

    return (
        <div style={{padding: 0}}>
            <Card
                title={<Space><ThunderboltOutlined/> 压测管理</Space>}
                extra={
                    <Space>
                        <Input.Search
                            allowClear
                            placeholder="搜 code / 名称 / URL"
                            style={{width: 240}}
                            onChange={(e) => setKeyword(e.target.value)}
                        />
                        <Button icon={<ReloadOutlined/>} onClick={load}>刷新</Button>
                        <Button type="primary" icon={<PlusOutlined/>} onClick={handleAdd}>新建压测</Button>
                    </Space>
                }
            >
                <Table
                    rowKey="id"
                    dataSource={filtered}
                    loading={loading}
                    pagination={{
                        pageSize: 20,
                        showSizeChanger: true,
                        pageSizeOptions: ['10', '20', '50', '100'],
                        showTotal: (t) => `共 ${t} 条`,
                    }}
                    scroll={{x: 1300}}
                    locale={{
                        emptyText: tests.length === 0
                            ? <EmptyState title="还没有压测场景" description="新建一个压测场景，设置并发与持续时间后即可触发运行"/>
                            : <EmptyState title="没有匹配的压测场景" description="换个关键词再试"/>
                    }}
                    columns={[
                        {title: 'ID', dataIndex: 'id', width: 60},
                        {title: 'Code', dataIndex: 'code', width: 130, render: (v) => <Tag color="blue">{v}</Tag>},
                        {title: '名称', dataIndex: 'name', width: 160, ellipsis: true},
                        {
                            title: '目标 URL', dataIndex: 'target_url', ellipsis: true,
                            render: (v) => <code style={{fontSize: 11}}>{v}</code>
                        },
                        {title: '方法', dataIndex: 'method', width: 80, render: (v) => <Tag>{v}</Tag>},
                        {
                            title: '并发 / 时长', width: 130,
                            render: (_, t: any) => `${t.concurrency} 并发 × ${t.duration_sec}s`
                        },
                        {
                            title: '阈值', width: 170,
                            render: (_, t: any) => (
                                <Space size={4}>
                                    <Tag color="orange">错误率 ≤ {t.max_error_rate_percent}%</Tag>
                                    {t.max_p95_ms != null && <Tag color="purple">P95 ≤ {t.max_p95_ms}ms</Tag>}
                                </Space>
                            )
                        },
                        {
                            title: '启用', dataIndex: 'enabled', width: 80,
                            render: (v, t: any) => (
                                <Switch checked={v === 1} onChange={async (c) => {
                                    await loadApi.toggle(t.id, c);
                                    load();
                                }}/>
                            )
                        },
                        {
                            title: '操作', width: 240, fixed: 'right',
                            render: (_, t: any) => (
                                <Space size={0}>
                                    <Button type="link" size="small" icon={<PlayCircleOutlined/>}
                                            onClick={() => handleRun(t)}>运行</Button>
                                    <Button type="link" size="small" icon={<HistoryOutlined/>}
                                            onClick={() => {
                                                setRunsTest(t);
                                                setRuns([]);
                                                setRunsOpen(true);
                                            }}>记录</Button>
                                    <Button type="link" size="small" onClick={() => handleEdit(t)}>编辑</Button>
                                    <Popconfirm
                                        title="确认删除该压测场景？"
                                        description="删除后不可恢复，历史压测运行记录保留。"
                                        okText="删除"
                                        okButtonProps={{danger: true}}
                                        cancelText="取消"
                                        onConfirm={() => handleDelete(t.id)}
                                    >
                                        <Button type="link" size="small" danger>删除</Button>
                                    </Popconfirm>
                                </Space>
                            )
                        },
                    ]}
                />
            </Card>

            <Modal
                title={editing ? '编辑压测场景' : '新建压测场景'}
                open={modalOpen}
                onCancel={() => setModalOpen(false)}
                onOk={handleSave}
                width={680}
                destroyOnHidden
            >
                <Form form={form} layout="vertical">
                    <Form.Item name="code" label="Code (唯一)" rules={[{required: true}]}>
                        <Input placeholder="如: order-api-smoke-load"/>
                    </Form.Item>
                    <Form.Item name="name" label="名称" rules={[{required: true}]}>
                        <Input placeholder="如: 下单接口 50 并发压测"/>
                    </Form.Item>
                    <Form.Item name="target_url" label="目标 URL" rules={[{required: true}]}>
                        <Input placeholder="https://staging.example.com/api/orders"/>
                    </Form.Item>
                    <Space style={{width: '100%'}} size="middle">
                        <Form.Item name="method" label="方法" initialValue="GET" style={{width: 120}}>
                            <Select options={['GET', 'POST', 'PUT', 'DELETE', 'PATCH', 'HEAD', 'OPTIONS'].map((m) => ({value: m, label: m}))}/>
                        </Form.Item>
                        <Form.Item name="concurrency" label="并发数" initialValue={10}>
                            <InputNumber min={1} max={500}/>
                        </Form.Item>
                        <Form.Item name="duration_sec" label="持续秒数" initialValue={10}>
                            <InputNumber min={1} max={3600}/>
                        </Form.Item>
                        <Form.Item name="ramp_sec" label="爬坡秒数" initialValue={0}>
                            <InputNumber min={0}/>
                        </Form.Item>
                        <Form.Item name="timeout_ms" label="超时 ms" initialValue={5000}>
                            <InputNumber min={100} max={120000}/>
                        </Form.Item>
                    </Space>
                    <Form.Item name="headers_json" label="请求头 JSON">
                        <Input.TextArea rows={2} placeholder='{"Authorization": "Bearer xxx"}'/>
                    </Form.Item>
                    <Form.Item name="body" label="请求体">
                        <Input.TextArea rows={3} placeholder='{"skuId": 1}'/>
                    </Form.Item>
                    <Space style={{width: '100%'}} size="middle">
                        <Form.Item name="expected_status" label="期望状态码 (空则 2xx)">
                            <InputNumber min={100} max={599} placeholder="200"/>
                        </Form.Item>
                        <Form.Item name="max_error_rate_percent" label="最大错误率 %" initialValue={1.0}>
                            <InputNumber min={0} max={100} step={0.5}/>
                        </Form.Item>
                        <Form.Item name="max_p95_ms" label="P95 上限 ms (空则不限)">
                            <InputNumber min={1} placeholder="500"/>
                        </Form.Item>
                        <Form.Item name="enabled" label="启用" initialValue={1}
                                   getValueProps={(v) => ({checked: v === 1})}
                                   getValueFromEvent={(checked) => (checked ? 1 : 0)}>
                            <Switch/>
                        </Form.Item>
                    </Space>
                    <Form.Item name="owner" label="负责人">
                        <Input placeholder="可选"/>
                    </Form.Item>
                    <Form.Item name="description" label="描述">
                        <Input.TextArea rows={2}/>
                    </Form.Item>
                </Form>
            </Modal>

            <Modal
                title={<Space><HistoryOutlined/> 压测运行记录{runsTest ? ` · ${runsTest.name}` : ''}</Space>}
                open={runsOpen}
                onCancel={() => setRunsOpen(false)}
                footer={[
                    <Button key="refresh" icon={<ReloadOutlined/>}
                            onClick={() => runsTest && loadRuns(runsTest.id)}>刷新</Button>,
                    <Button key="close" type="primary" onClick={() => setRunsOpen(false)}>关闭</Button>,
                ]}
                width={1200}
                destroyOnHidden
            >
                <Table
                    rowKey="id"
                    size="small"
                    dataSource={runs}
                    loading={runsLoading}
                    pagination={false}
                    scroll={{x: 1200}}
                    locale={{
                        emptyText: <EmptyState title="还没有运行记录" description="关闭弹窗后点击「运行」触发一次压测"/>
                    }}
                    expandable={{
                        expandedRowRender: (r: any) => (
                            <div style={{fontSize: 12}}>
                                <div><b>状态码分布：</b><code>{r.status_counts || '-'}</code></div>
                                <div style={{marginTop: 4}}><b>错误样本：</b><code>{r.error_samples || '-'}</code></div>
                            </div>
                        ),
                    }}
                    columns={[
                        {
                            title: 'Run Code', dataIndex: 'run_code', width: 210,
                            render: (v) => <code style={{fontSize: 11}}>{v}</code>
                        },
                        {
                            title: '状态', dataIndex: 'status', width: 100,
                            render: (s) => <Tag color={statusColors[s] || 'default'}>{s}</Tag>
                        },
                        {
                            title: '总请求', dataIndex: 'total_requests', width: 90,
                            render: (v) => v ?? '-'
                        },
                        {
                            title: '成功 / 失败', width: 110,
                            render: (_, r: any) => (
                                <Space size={4}>
                                    <Tag color="success">{r.success_requests ?? 0}</Tag>
                                    <Tag color={r.failed_requests > 0 ? 'error' : 'default'}>{r.failed_requests ?? 0}</Tag>
                                </Space>
                            )
                        },
                        {
                            title: '错误率', dataIndex: 'error_rate', width: 90,
                            render: fmtPct
                        },
                        {
                            title: 'QPS', dataIndex: 'qps', width: 90,
                            render: (v) => v ?? '-'
                        },
                        {
                            title: '平均', dataIndex: 'avg_ms', width: 90,
                            render: fmtMs
                        },
                        {
                            title: 'P50', dataIndex: 'p50_ms', width: 80,
                            render: fmtMs
                        },
                        {
                            title: 'P95', dataIndex: 'p95_ms', width: 80,
                            render: (v) => <Tooltip title="95% 请求延迟不超过该值"><span>{fmtMs(v)}</span></Tooltip>
                        },
                        {
                            title: 'P99', dataIndex: 'p99_ms', width: 80,
                            render: fmtMs
                        },
                        {
                            title: '耗时', dataIndex: 'elapsed_ms', width: 90,
                            render: fmtMs
                        },
                        {
                            title: '开始时间', dataIndex: 'started_at', width: 160,
                            ellipsis: true
                        },
                        {
                            title: '操作', width: 80, fixed: 'right',
                            render: (_, r: any) => (
                                r.status === 'running'
                                    ? <Button type="link" size="small" danger onClick={() => handleAbort(r.id)}>中止</Button>
                                    : '-'
                            )
                        },
                    ]}
                />
            </Modal>
        </div>
    );
};

export default LoadTest;
