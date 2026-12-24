import React, {useEffect, useMemo, useState} from 'react';
import {Button, Card, Form, Input, InputNumber, message, Modal, Popconfirm, Select, Space, Switch, Table, Tag} from 'antd';
import {EmptyState} from '@yuku123/z-frontend-common/ui';
import {FileSearchOutlined, HistoryOutlined, PlayCircleOutlined, PlusOutlined, ReloadOutlined, RobotOutlined} from '@ant-design/icons';
import {evalApi} from '../services/api';

/**
 * AI 评测回归 — 评测集/用例 CRUD / 触发回归 / 运行记录与逐用例结果.
 * 路径: /z-qa/eval
 */
const EvalDatasets: React.FC = () => {
    const [datasets, setDatasets] = useState<any[]>([]);
    const [loading, setLoading] = useState(false);
    const [keyword, setKeyword] = useState('');
    const [modalOpen, setModalOpen] = useState(false);
    const [editing, setEditing] = useState<any>(null);
    const [form] = Form.useForm();

    const [casesOpen, setCasesOpen] = useState(false);
    const [casesDataset, setCasesDataset] = useState<any>(null);
    const [cases, setCases] = useState<any[]>([]);
    const [casesLoading, setCasesLoading] = useState(false);
    const [caseModalOpen, setCaseModalOpen] = useState(false);
    const [editingCase, setEditingCase] = useState<any>(null);
    const [caseForm] = Form.useForm();

    const [runsOpen, setRunsOpen] = useState(false);
    const [runsDataset, setRunsDataset] = useState<any>(null);
    const [runs, setRuns] = useState<any[]>([]);
    const [runsLoading, setRunsLoading] = useState(false);
    const [resultsOpen, setResultsOpen] = useState(false);
    const [resultsRun, setResultsRun] = useState<any>(null);
    const [results, setResults] = useState<any[]>([]);
    const [resultsLoading, setResultsLoading] = useState(false);

    const load = async () => {
        setLoading(true);
        try {
            const res = await evalApi.datasets();
            setDatasets(res?.content || []);
        } finally {
            setLoading(false);
        }
    };

    const loadRuns = async (datasetId: number, silent = false) => {
        if (!silent) setRunsLoading(true);
        try {
            const res = await evalApi.runs(datasetId, 50);
            setRuns(res?.content || []);
        } finally {
            if (!silent) setRunsLoading(false);
        }
    };

    const loadCases = async (datasetId: number) => {
        setCasesLoading(true);
        try {
            const res = await evalApi.cases({datasetId});
            setCases(res?.content || []);
        } finally {
            setCasesLoading(false);
        }
    };

    const loadResults = async (runId: number) => {
        setResultsLoading(true);
        try {
            const res = await evalApi.results(runId, 500);
            setResults(res?.content || []);
        } finally {
            setResultsLoading(false);
        }
    };

    useEffect(() => {
        load();
    }, []);

    useEffect(() => {
        if (!runsOpen || !runsDataset) return;
        loadRuns(runsDataset.id);
        const timer = setInterval(() => loadRuns(runsDataset.id, true), 2000);
        return () => clearInterval(timer);
    }, [runsOpen, runsDataset?.id]);

    const filtered = useMemo(() => {
        const kw = keyword.trim().toLowerCase();
        if (!kw) return datasets;
        return datasets.filter((d) => [d.code, d.name, d.target_url, d.model, d.owner]
            .some((v) => v && String(v).toLowerCase().includes(kw)));
    }, [datasets, keyword]);

    const handleAdd = () => {
        setEditing(null);
        form.resetFields();
        form.setFieldsValue({
            judge_type: 'CONTAINS',
            pass_threshold: 80,
            max_regression_drop: 0,
            timeout_ms: 30000,
            enabled: 1,
        });
        setModalOpen(true);
    };

    const handleEdit = (d: any) => {
        setEditing(d);
        form.setFieldsValue(d);
        setModalOpen(true);
    };

    const handleSave = async () => {
        try {
            const v = await form.validateFields();
            const payload = {...v, id: editing?.id};
            const res: any = editing ? await evalApi.updateDataset(payload) : await evalApi.addDataset(payload);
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
            const res: any = await evalApi.removeDataset(id);
            if (res && res.success === false) {
                message.error('删除失败: ' + (res.msg || ''));
                return;
            }
            message.success('删除成功');
            load();
        } catch (e: any) {
            message.error('删除失败: ' + (e?.message || e));
        }
    };

    const handleRun = async (d: any) => {
        try {
            const res: any = await evalApi.run(d.id, 'console');
            if (res && res.success === false) {
                message.error('触发失败: ' + (res.msg || ''));
                return;
            }
            message.success('已触发评测回归，正在异步执行');
            setRunsDataset(d);
            setRuns([]);
            setRunsOpen(true);
        } catch (e: any) {
            message.error('触发失败: ' + (e?.message || e));
        }
    };

    const handleAbort = async (runId: number) => {
        try {
            await evalApi.abortRun(runId);
            message.success('已请求中止');
            if (runsDataset) loadRuns(runsDataset.id, true);
        } catch (e: any) {
            message.error('中止失败: ' + (e?.message || e));
        }
    };

    const openCases = (d: any) => {
        setCasesDataset(d);
        setCases([]);
        setCasesOpen(true);
        loadCases(d.id);
    };

    const handleAddCase = () => {
        setEditingCase(null);
        caseForm.resetFields();
        caseForm.setFieldsValue({enabled: 1});
        setCaseModalOpen(true);
    };

    const handleEditCase = (c: any) => {
        setEditingCase(c);
        caseForm.setFieldsValue(c);
        setCaseModalOpen(true);
    };

    const handleSaveCase = async () => {
        try {
            const v = await caseForm.validateFields();
            if (!casesDataset) return;
            const payload = {...v, dataset_id: casesDataset.id, id: editingCase?.id};
            const res: any = editingCase ? await evalApi.updateCase(payload) : await evalApi.addCase(payload);
            if (res && res.success === false) {
                message.error('保存失败: ' + (res.msg || '参数校验未通过'));
                return;
            }
            message.success(editingCase ? '更新成功' : '新增成功');
            setCaseModalOpen(false);
            loadCases(casesDataset.id);
        } catch (e: any) {
            if (e?.errorFields) return;
            message.error('保存失败: ' + (e?.message || e));
        }
    };

    const handleDeleteCase = async (id: number) => {
        try {
            await evalApi.removeCase(id);
            message.success('删除成功');
            if (casesDataset) loadCases(casesDataset.id);
        } catch (e: any) {
            message.error('删除失败: ' + (e?.message || e));
        }
    };

    const openResults = (r: any) => {
        setResultsRun(r);
        setResults([]);
        setResultsOpen(true);
        loadResults(r.id);
    };

    const statusColors: Record<string, string> = {
        running: 'processing', success: 'success', failed: 'error', cancelled: 'warning',
    };

    const fmtPct = (v: any) => (v === null || v === undefined ? '-' : `${Number(v).toFixed(2)}%`);

    return (
        <div style={{padding: 0}}>
            <Card
                title={<Space><RobotOutlined/> AI 评测回归</Space>}
                extra={
                    <Space>
                        <Input.Search
                            allowClear
                            placeholder="搜 code / 名称 / URL / 模型"
                            style={{width: 260}}
                            onChange={(e) => setKeyword(e.target.value)}
                        />
                        <Button icon={<ReloadOutlined/>} onClick={load}>刷新</Button>
                        <Button type="primary" icon={<PlusOutlined/>} onClick={handleAdd}>新建评测集</Button>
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
                    scroll={{x: 1400}}
                    locale={{
                        emptyText: datasets.length === 0
                            ? <EmptyState title="还没有评测集" description="新建一个评测集，填好目标模型与 prompt 模板后即可添加用例并触发回归"/>
                            : <EmptyState title="没有匹配的评测集" description="换个关键词再试"/>
                    }}
                    columns={[
                        {title: 'ID', dataIndex: 'id', width: 60},
                        {title: 'Code', dataIndex: 'code', width: 140, render: (v) => <Tag color="blue">{v}</Tag>},
                        {title: '名称', dataIndex: 'name', width: 160, ellipsis: true},
                        {
                            title: '目标 URL', dataIndex: 'target_url', ellipsis: true,
                            render: (v) => <code style={{fontSize: 11}}>{v}</code>
                        },
                        {title: '模型', dataIndex: 'model', width: 130, ellipsis: true, render: (v) => v || '-'},
                        {
                            title: '判定', dataIndex: 'judge_type', width: 130,
                            render: (v) => <Tag color="geekblue">{v}</Tag>
                        },
                        {
                            title: '阈值 / 容差', width: 160,
                            render: (_, d: any) => (
                                <Space size={4}>
                                    <Tag color="orange">通过率 ≥ {d.pass_threshold}%</Tag>
                                    <Tag color="purple">跌幅 ≤ {d.max_regression_drop}%</Tag>
                                </Space>
                            )
                        },
                        {
                            title: '启用', dataIndex: 'enabled', width: 80,
                            render: (v, d: any) => (
                                <Switch checked={v === 1} onChange={async (c) => {
                                    await evalApi.toggleDataset(d.id, c);
                                    load();
                                }}/>
                            )
                        },
                        {
                            title: '操作', width: 290, fixed: 'right',
                            render: (_, d: any) => (
                                <Space size={0}>
                                    <Button type="link" size="small" icon={<PlayCircleOutlined/>}
                                            onClick={() => handleRun(d)}>运行</Button>
                                    <Button type="link" size="small" icon={<HistoryOutlined/>}
                                            onClick={() => {
                                                setRunsDataset(d);
                                                setRuns([]);
                                                setRunsOpen(true);
                                            }}>记录</Button>
                                    <Button type="link" size="small" icon={<FileSearchOutlined/>}
                                            onClick={() => openCases(d)}>用例</Button>
                                    <Button type="link" size="small" onClick={() => handleEdit(d)}>编辑</Button>
                                    <Popconfirm
                                        title="确认删除该评测集？"
                                        description="删除后不可恢复，历史运行记录保留。"
                                        okText="删除"
                                        okButtonProps={{danger: true}}
                                        cancelText="取消"
                                        onConfirm={() => handleDelete(d.id)}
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
                title={editing ? '编辑评测集' : '新建评测集'}
                open={modalOpen}
                onCancel={() => setModalOpen(false)}
                onOk={handleSave}
                width={720}
                destroyOnHidden
            >
                <Form form={form} layout="vertical">
                    <Space style={{width: '100%'}} size="middle">
                        <Form.Item name="code" label="Code (唯一)" rules={[{required: true}]}>
                            <Input placeholder="如: product-chat-qa"/>
                        </Form.Item>
                        <Form.Item name="name" label="名称" rules={[{required: true}]}>
                            <Input placeholder="如: 产品对话回归集"/>
                        </Form.Item>
                    </Space>
                    <Form.Item name="target_url" label="目标 URL (OpenAI 兼容 /v1/chat/completions)" rules={[{required: true}]}>
                        <Input placeholder="http://127.0.0.1:8080/v1/chat/completions"/>
                    </Form.Item>
                    <Space style={{width: '100%'}} size="middle">
                        <Form.Item name="model" label="模型">
                            <Input placeholder="如: gpt-4o-mini" style={{width: 200}}/>
                        </Form.Item>
                        <Form.Item name="judge_type" label="判定类型" initialValue="CONTAINS" style={{width: 170}}>
                            <Select options={['EXACT', 'CONTAINS', 'NOT_CONTAINS', 'REGEX'].map((j) => ({value: j, label: j}))}/>
                        </Form.Item>
                        <Form.Item name="pass_threshold" label="通过率阈值 %" initialValue={80}>
                            <InputNumber min={0} max={100} step={1}/>
                        </Form.Item>
                        <Form.Item name="max_regression_drop" label="最大跌幅 %" initialValue={0}>
                            <InputNumber min={0} max={100} step={1}/>
                        </Form.Item>
                        <Form.Item name="timeout_ms" label="超时 ms" initialValue={30000}>
                            <InputNumber min={100} max={120000}/>
                        </Form.Item>
                    </Space>
                    <Form.Item name="prompt_template" label={'Prompt 模板 (占位符 {{input}} 或 ${input})'}>
                        <Input.TextArea rows={3} placeholder='请回答：{{input}}'/>
                    </Form.Item>
                    <Form.Item name="headers_json" label="请求头 JSON">
                        <Input.TextArea rows={2} placeholder='{"Authorization": "Bearer xxx"}'/>
                    </Form.Item>
                    <Form.Item name="judge_config" label="判定配置 JSON (可选：keywords 数组 / forbidden 数组 / pattern)">
                        <Input.TextArea rows={2} placeholder='{"keywords": ["北京", "上海"]}'/>
                    </Form.Item>
                    <Space style={{width: '100%'}} size="middle">
                        <Form.Item name="owner" label="负责人">
                            <Input placeholder="可选"/>
                        </Form.Item>
                        <Form.Item name="enabled" label="启用" initialValue={1}
                                   getValueProps={(v) => ({checked: v === 1})}
                                   getValueFromEvent={(checked) => (checked ? 1 : 0)}>
                            <Switch/>
                        </Form.Item>
                    </Space>
                    <Form.Item name="description" label="描述">
                        <Input.TextArea rows={2}/>
                    </Form.Item>
                </Form>
            </Modal>

            <Modal
                title={<Space><FileSearchOutlined/> 评测用例{casesDataset ? ` · ${casesDataset.name}` : ''}</Space>}
                open={casesOpen}
                onCancel={() => setCasesOpen(false)}
                footer={[
                    <Button key="add" type="primary" icon={<PlusOutlined/>} onClick={handleAddCase}>新建用例</Button>,
                    <Button key="close" onClick={() => setCasesOpen(false)}>关闭</Button>,
                ]}
                width={1000}
                destroyOnHidden
            >
                <Table
                    rowKey="id"
                    size="small"
                    dataSource={cases}
                    loading={casesLoading}
                    pagination={false}
                    scroll={{x: 980}}
                    locale={{
                        emptyText: <EmptyState title="还没有评测用例" description="点击「新建用例」录入输入文本与期望输出"/>
                    }}
                    columns={[
                        {title: 'ID', dataIndex: 'id', width: 60},
                        {title: '名称', dataIndex: 'name', width: 180, ellipsis: true},
                        {title: '输入', dataIndex: 'input_text', ellipsis: true},
                        {title: '期望输出', dataIndex: 'expected_output', width: 200, ellipsis: true, render: (v) => v || '-'},
                        {
                            title: '启用', dataIndex: 'enabled', width: 80,
                            render: (v) => <Tag color={v === 1 ? 'success' : 'default'}>{v === 1 ? '是' : '否'}</Tag>
                        },
                        {
                            title: '操作', width: 130, fixed: 'right',
                            render: (_, c: any) => (
                                <Space size={0}>
                                    <Button type="link" size="small" onClick={() => handleEditCase(c)}>编辑</Button>
                                    <Popconfirm
                                        title="确认删除该用例？"
                                        description="删除后不可恢复。"
                                        okText="删除"
                                        okButtonProps={{danger: true}}
                                        cancelText="取消"
                                        onConfirm={() => handleDeleteCase(c.id)}
                                    >
                                        <Button type="link" size="small" danger>删除</Button>
                                    </Popconfirm>
                                </Space>
                            )
                        },
                    ]}
                />
            </Modal>

            <Modal
                title={editingCase ? '编辑评测用例' : '新建评测用例'}
                open={caseModalOpen}
                onCancel={() => setCaseModalOpen(false)}
                onOk={handleSaveCase}
                width={640}
                destroyOnHidden
            >
                <Form form={caseForm} layout="vertical">
                    <Form.Item name="name" label="名称 (空则取输入前 40 字)">
                        <Input placeholder="可选"/>
                    </Form.Item>
                    <Form.Item name="input_text" label="输入文本" rules={[{required: true}]}>
                        <Input.TextArea rows={3} placeholder="渲染进 prompt 模板 {{input}} 的内容"/>
                    </Form.Item>
                    <Form.Item name="expected_output" label="期望输出">
                        <Input.TextArea rows={2} placeholder="CONTAINS 用 | 或 , 分隔关键词；REGEX 缺省作 pattern"/>
                    </Form.Item>
                    <Form.Item name="judge_config" label="用例级判定配置 JSON (可选，覆盖评测集配置)">
                        <Input.TextArea rows={2} placeholder='{"pattern": "\\\\d{3}"}'/>
                    </Form.Item>
                    <Form.Item name="enabled" label="启用" initialValue={1}
                               getValueProps={(v) => ({checked: v === 1})}
                               getValueFromEvent={(checked) => (checked ? 1 : 0)}>
                        <Switch/>
                    </Form.Item>
                </Form>
            </Modal>

            <Modal
                title={<Space><HistoryOutlined/> 评测运行记录{runsDataset ? ` · ${runsDataset.name}` : ''}</Space>}
                open={runsOpen}
                onCancel={() => setRunsOpen(false)}
                footer={[
                    <Button key="refresh" icon={<ReloadOutlined/>}
                            onClick={() => runsDataset && loadRuns(runsDataset.id)}>刷新</Button>,
                    <Button key="close" type="primary" onClick={() => setRunsOpen(false)}>关闭</Button>,
                ]}
                width={1250}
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
                        emptyText: <EmptyState title="还没有运行记录" description="关闭弹窗后点击「运行」触发一次评测回归"/>
                    }}
                    columns={[
                        {
                            title: 'Run Code', dataIndex: 'run_code', width: 205,
                            render: (v) => <code style={{fontSize: 11}}>{v}</code>
                        },
                        {
                            title: '状态', dataIndex: 'status', width: 95,
                            render: (s) => <Tag color={statusColors[s] || 'default'}>{s}</Tag>
                        },
                        {
                            title: '通过率', dataIndex: 'pass_rate', width: 90,
                            render: (v) => <Tag color={v >= 80 ? 'success' : 'warning'}>{fmtPct(v)}</Tag>
                        },
                        {
                            title: '用例 通过/失败/异常', width: 150,
                            render: (_, r: any) => (
                                <Space size={4}>
                                    <Tag color="success">{r.passed_cases ?? 0}</Tag>
                                    <Tag color={r.failed_cases > 0 ? 'error' : 'default'}>{r.failed_cases ?? 0}</Tag>
                                    <Tag color={r.error_cases > 0 ? 'warning' : 'default'}>{r.error_cases ?? 0}</Tag>
                                </Space>
                            )
                        },
                        {
                            title: '基线变化', width: 120,
                            render: (_, r: any) => r.pass_rate_delta == null
                                ? <Tag>首次</Tag>
                                : <Tag color={r.pass_rate_delta < 0 ? 'error' : 'success'}>
                                    {r.pass_rate_delta > 0 ? '+' : ''}{Number(r.pass_rate_delta).toFixed(2)}%
                                </Tag>
                        },
                        {
                            title: '回归', dataIndex: 'regression', width: 80,
                            render: (v) => v === 1 ? <Tag color="error">有回归</Tag> : <Tag color="success">无</Tag>
                        },
                        {title: 'Tokens', dataIndex: 'total_tokens', width: 90, render: (v) => v ?? '-'},
                        {title: '耗时', dataIndex: 'elapsed_ms', width: 90, render: (v) => v == null ? '-' : `${v}ms`},
                        {title: '开始时间', dataIndex: 'started_at', width: 160, ellipsis: true},
                        {
                            title: '操作', width: 120, fixed: 'right',
                            render: (_, r: any) => (
                                <Space size={0}>
                                    <Button type="link" size="small" onClick={() => openResults(r)}>结果</Button>
                                    {r.status === 'running' &&
                                        <Button type="link" size="small" danger onClick={() => handleAbort(r.id)}>中止</Button>}
                                </Space>
                            )
                        },
                    ]}
                />
            </Modal>

            <Modal
                title={<Space><FileSearchOutlined/> 逐用例结果{resultsRun ? ` · ${resultsRun.run_code}` : ''}</Space>}
                open={resultsOpen}
                onCancel={() => setResultsOpen(false)}
                footer={[
                    <Button key="refresh" icon={<ReloadOutlined/>}
                            onClick={() => resultsRun && loadResults(resultsRun.id)}>刷新</Button>,
                    <Button key="close" type="primary" onClick={() => setResultsOpen(false)}>关闭</Button>,
                ]}
                width={1250}
                destroyOnHidden
            >
                {resultsRun && resultsRun.regression === 1 && (
                    <div style={{marginBottom: 8}}>
                        <b>回归用例：</b>
                        <code style={{fontSize: 12}}>{resultsRun.regressed_cases || '-'}</code>
                    </div>
                )}
                <Table
                    rowKey="id"
                    size="small"
                    dataSource={results}
                    loading={resultsLoading}
                    pagination={false}
                    scroll={{x: 1200}}
                    locale={{
                        emptyText: <EmptyState title="还没有结果" description="等待评测执行完成或刷新"/>
                    }}
                    expandable={{
                        expandedRowRender: (r: any) => (
                            <div style={{fontSize: 12}}>
                                <div><b>输入：</b><code>{r.input_text || '-'}</code></div>
                                <div style={{marginTop: 4}}><b>期望：</b><code>{r.expected_output || '-'}</code></div>
                                <div style={{marginTop: 4}}><b>实际：</b><code>{r.actual_output || '-'}</code></div>
                                <div style={{marginTop: 4}}><b>判定详情：</b><code>{r.judge_detail || '-'}</code></div>
                                {r.error_message && (
                                    <div style={{marginTop: 4}}><b>错误：</b><code style={{color: '#cf1322'}}>{r.error_message}</code></div>
                                )}
                            </div>
                        ),
                    }}
                    columns={[
                        {title: '用例 ID', dataIndex: 'case_id', width: 80},
                        {title: '用例名称', dataIndex: 'case_name', width: 180, ellipsis: true},
                        {
                            title: '结果', dataIndex: 'passed', width: 80,
                            render: (v) => <Tag color={v === 1 ? 'success' : 'error'}>{v === 1 ? '通过' : '未通过'}</Tag>
                        },
                        {title: '得分', dataIndex: 'score', width: 70, render: (v) => v ?? '-'},
                        {title: '延迟', dataIndex: 'latency_ms', width: 90, render: (v) => v == null ? '-' : `${v}ms`},
                        {title: 'Tokens', dataIndex: 'tokens', width: 80, render: (v) => v ?? '-'},
                        {title: '实际输出', dataIndex: 'actual_output', ellipsis: true, render: (v) => v || '-'},
                    ]}
                />
            </Modal>
        </div>
    );
};

export default EvalDatasets;
