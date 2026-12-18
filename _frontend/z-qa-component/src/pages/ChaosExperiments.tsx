import React, {useEffect, useMemo, useState} from 'react';
import {Button, Card, Form, Input, InputNumber, message, Modal, Popconfirm, Select, Space, Switch, Table, Tag} from 'antd';
import {EmptyState} from '@yuku123/z-frontend-common/ui';
import {ExperimentOutlined, HistoryOutlined, PlusOutlined, ReloadOutlined} from '@ant-design/icons';
import {chaosApi} from '../services/api';

/**
 * 混沌工程 — 故障注入实验 CRUD / 启停 / 注入事件记录.
 * 启用的实验会在 QA 套件或计划执行 API 步骤时，按 URL 模式 + 方法命中并注入故障。
 * 路径: /z-qa/chaos
 */
const FAULT_HINTS: Record<string, string> = {
    LATENCY: '延迟后正常请求，参数: {"delayMs": 500}',
    HTTP_ERROR: '不发真实请求直接返回伪造响应，参数: {"status": 503, "body": "{\\"code\\":503}"}',
    TIMEOUT: '触发读取超时，参数: {"delayMs": 0}',
    ABORT: '直接断连，参数: {}',
};

const faultColors: Record<string, string> = {
    LATENCY: 'orange', HTTP_ERROR: 'red', ABORT: 'volcano', TIMEOUT: 'purple',
};

const ChaosExperiments: React.FC = () => {
    const [experiments, setExperiments] = useState<any[]>([]);
    const [loading, setLoading] = useState(false);
    const [keyword, setKeyword] = useState('');
    const [modalOpen, setModalOpen] = useState(false);
    const [editing, setEditing] = useState<any>(null);
    const [form] = Form.useForm();
    const faultType = Form.useWatch('fault_type', form);

    const [events, setEvents] = useState<any[]>([]);
    const [eventsLoading, setEventsLoading] = useState(false);

    const load = async () => {
        setLoading(true);
        try {
            const res = await chaosApi.list();
            setExperiments(res?.content || []);
        } finally {
            setLoading(false);
        }
    };

    const loadEvents = async () => {
        setEventsLoading(true);
        try {
            const res = await chaosApi.events({limit: 50});
            setEvents(res?.content || []);
        } finally {
            setEventsLoading(false);
        }
    };

    useEffect(() => {
        load();
        loadEvents();
    }, []);

    const filtered = useMemo(() => {
        const kw = keyword.trim().toLowerCase();
        if (!kw) return experiments;
        return experiments.filter((e) => [e.code, e.name, e.target_pattern, e.fault_type, e.owner]
            .some((v) => v && String(v).toLowerCase().includes(kw)));
    }, [experiments, keyword]);

    const handleAdd = () => {
        setEditing(null);
        form.resetFields();
        form.setFieldsValue({
            method: '*',
            fault_type: 'LATENCY',
            fault_params: '{"delayMs":500}',
            rate_percent: 100,
            enabled: 0,
        });
        setModalOpen(true);
    };

    const handleEdit = (e: any) => {
        setEditing(e);
        form.setFieldsValue(e);
        setModalOpen(true);
    };

    const handleSave = async () => {
        try {
            const v = await form.validateFields();
            const payload = {...v, id: editing?.id};
            const res: any = editing ? await chaosApi.update(payload) : await chaosApi.add(payload);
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

    const handleToggle = async (e: any, enabled: boolean) => {
        const res: any = await chaosApi.toggle(e.id, enabled);
        if (res && res.success === false) {
            message.error('操作失败: ' + (res.msg || ''));
            return;
        }
        message.success(enabled ? '实验已启用，匹配请求将注入故障' : '实验已停用');
        load();
    };

    const handleDelete = async (id: number) => {
        try {
            await chaosApi.remove(id);
            message.success('删除成功');
            load();
        } catch (e: any) {
            message.error('删除失败: ' + (e?.message || e));
        }
    };

    return (
        <div style={{padding: 0}}>
            <Card
                title={<Space><ExperimentOutlined/> 混沌实验</Space>}
                extra={
                    <Space>
                        <Input.Search
                            allowClear
                            placeholder="搜 code / 名称 / 目标 / 类型"
                            style={{width: 260}}
                            onChange={(e) => setKeyword(e.target.value)}
                        />
                        <Button icon={<ReloadOutlined/>} onClick={() => {
                            load();
                            loadEvents();
                        }}>刷新</Button>
                        <Button type="primary" icon={<PlusOutlined/>} onClick={handleAdd}>新建实验</Button>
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
                    scroll={{x: 1200}}
                    locale={{
                        emptyText: experiments.length === 0
                            ? <EmptyState title="还没有混沌实验" description="新建实验并显式启用，QA 套件/计划执行时将对命中请求注入故障"/>
                            : <EmptyState title="没有匹配的混沌实验" description="换个关键词再试"/>
                    }}
                    columns={[
                        {title: 'ID', dataIndex: 'id', width: 60},
                        {title: 'Code', dataIndex: 'code', width: 140, render: (v) => <Tag color="blue">{v}</Tag>},
                        {title: '名称', dataIndex: 'name', width: 160, ellipsis: true},
                        {
                            title: '目标模式', dataIndex: 'target_pattern', ellipsis: true,
                            render: (v) => <code style={{fontSize: 11}}>{v}</code>
                        },
                        {title: '方法', dataIndex: 'method', width: 80, render: (v) => <Tag>{v || '*'}</Tag>},
                        {
                            title: '故障类型', dataIndex: 'fault_type', width: 120,
                            render: (v) => <Tag color={faultColors[v] || 'default'}>{v}</Tag>
                        },
                        {
                            title: '参数', dataIndex: 'fault_params', ellipsis: true,
                            render: (v) => <code style={{fontSize: 11}}>{v || '{}'}</code>
                        },
                        {
                            title: '概率', dataIndex: 'rate_percent', width: 80,
                            render: (v) => `${v ?? 100}%`
                        },
                        {
                            title: '启用', dataIndex: 'enabled', width: 80,
                            render: (v, e: any) => (
                                <Switch checked={v === 1} onChange={(c) => handleToggle(e, c)}/>
                            )
                        },
                        {
                            title: '操作', width: 130, fixed: 'right',
                            render: (_, e: any) => (
                                <Space size={0}>
                                    <Button type="link" size="small" onClick={() => handleEdit(e)}>编辑</Button>
                                    <Popconfirm
                                        title="确认删除该混沌实验？"
                                        description="删除后不再注入故障，历史注入事件保留。"
                                        okText="删除"
                                        okButtonProps={{danger: true}}
                                        cancelText="取消"
                                        onConfirm={() => handleDelete(e.id)}
                                    >
                                        <Button type="link" size="small" danger>删除</Button>
                                    </Popconfirm>
                                </Space>
                            )
                        },
                    ]}
                />
            </Card>

            <Card
                style={{marginTop: 16}}
                title={<Space><HistoryOutlined/> 最近注入事件</Space>}
                extra={<Button size="small" icon={<ReloadOutlined/>} onClick={loadEvents}>刷新</Button>}
            >
                <Table
                    rowKey="id"
                    size="small"
                    dataSource={events}
                    loading={eventsLoading}
                    pagination={{pageSize: 10, showSizeChanger: false, showTotal: (t) => `共 ${t} 条`}}
                    locale={{
                        emptyText: <EmptyState title="还没有注入事件" description="启用实验后执行 QA 套件或计划，命中请求会在这里留下记录"/>
                    }}
                    columns={[
                        {title: '时间', dataIndex: 'gmt_create', width: 170},
                        {title: '实验', dataIndex: 'experiment_code', width: 140, render: (v) => <Tag color="blue">{v}</Tag>},
                        {
                            title: '故障类型', dataIndex: 'fault_type', width: 110,
                            render: (v) => <Tag color={faultColors[v] || 'default'}>{v}</Tag>
                        },
                        {title: '方法', dataIndex: 'target_method', width: 80},
                        {
                            title: '命中 URL', dataIndex: 'target_url', ellipsis: true,
                            render: (v) => <code style={{fontSize: 11}}>{v}</code>
                        },
                        {
                            title: '步骤', width: 150, ellipsis: true,
                            render: (_, ev: any) => ev.step_no != null ? `#${ev.step_no} ${ev.step_name || ''}` : '-'
                        },
                        {title: '故障摘要', dataIndex: 'detail', width: 160, ellipsis: true},
                    ]}
                />
            </Card>

            <Modal
                title={editing ? '编辑混沌实验' : '新建混沌实验'}
                open={modalOpen}
                onCancel={() => setModalOpen(false)}
                onOk={handleSave}
                width={620}
                destroyOnHidden
            >
                <Form form={form} layout="vertical">
                    <Form.Item name="code" label="Code (唯一)" rules={[{required: true}]}>
                        <Input placeholder="如: order-api-503"/>
                    </Form.Item>
                    <Form.Item name="name" label="名称" rules={[{required: true}]}>
                        <Input placeholder="如: 下单接口注入 503"/>
                    </Form.Item>
                    <Form.Item name="target_pattern" label="目标 URL 匹配模式" rules={[{required: true}]}
                               extra="支持 * glob 或子串匹配，逗号分隔多个模式，如 /api/orders/* 或 /api/orders/*,/api/pay/*">
                        <Input placeholder="/api/orders/*"/>
                    </Form.Item>
                    <Space style={{width: '100%'}} size="middle" align="start">
                        <Form.Item name="method" label="方法" initialValue="*" style={{width: 140}}>
                            <Select options={['*', 'GET', 'POST', 'PUT', 'DELETE', 'PATCH', 'HEAD', 'OPTIONS']
                                .map((m) => ({value: m, label: m === '*' ? '* (任意)' : m}))}/>
                        </Form.Item>
                        <Form.Item name="fault_type" label="故障类型" rules={[{required: true}]} style={{width: 180}}>
                            <Select
                                    options={['LATENCY', 'HTTP_ERROR', 'TIMEOUT', 'ABORT']
                                        .map((f) => ({value: f, label: f}))}/>
                        </Form.Item>
                        <Form.Item name="rate_percent" label="注入概率 %" initialValue={100}>
                            <InputNumber min={0} max={100}/>
                        </Form.Item>
                        <Form.Item name="enabled" label="启用" initialValue={0}
                                   getValueProps={(v) => ({checked: v === 1})}
                                   getValueFromEvent={(checked) => (checked ? 1 : 0)}>
                            <Switch/>
                        </Form.Item>
                    </Space>
                    <Form.Item name="fault_params" label="故障参数 JSON"
                               extra={FAULT_HINTS[faultType] || '按故障类型填写 JSON 参数'}>
                        <Input.TextArea rows={3} placeholder='{"delayMs": 500}'/>
                    </Form.Item>
                    <Form.Item name="owner" label="负责人">
                        <Input placeholder="可选"/>
                    </Form.Item>
                    <Form.Item name="description" label="描述">
                        <Input.TextArea rows={2}/>
                    </Form.Item>
                </Form>
            </Modal>
        </div>
    );
};

export default ChaosExperiments;
