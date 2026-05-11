<template>
  <div class="page-shell">
    <div class="toolbar">
      <div>
        <h2 class="section-title">用户管理</h2>
        <p class="muted mt-1">查询账号、查看角色并启用或停用用户。</p>
      </div>
      <div class="flex gap-2">
        <el-input v-model="query.keyword" clearable placeholder="搜索用户名或昵称" @keyup.enter="load" />
        <el-button type="primary" :icon="Search" @click="load">搜索</el-button>
      </div>
    </div>

    <el-table v-loading="loading" :data="rows" class="rounded-md border border-slate-200" empty-text="暂无用户">
      <el-table-column prop="username" label="用户名" min-width="140" />
      <el-table-column prop="nickname" label="昵称" min-width="140" />
      <el-table-column label="角色" min-width="160">
        <template #default="{ row }">
          <el-tag v-for="role in row.roles" :key="role" class="mr-1" effect="plain">{{ role }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="email" label="邮箱" min-width="180" />
      <el-table-column label="状态" width="110">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '启用' : '停用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="{ row }">
          <el-button size="small" :type="row.status === 1 ? 'warning' : 'success'" @click="toggle(row)">
            {{ row.status === 1 ? '停用' : '启用' }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="mt-4 flex justify-end">
      <el-pagination
        layout="total, prev, pager, next, sizes"
        :total="total"
        v-model:current-page="query.page"
        v-model:page-size="query.size"
        @current-change="load"
        @size-change="load"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { updateUserStatusApi, usersPageApi } from '../../api/users'
import type { User } from '../../types/api'

const loading = ref(false)
const rows = ref<User[]>([])
const total = ref(0)
const query = reactive({ page: 1, size: 10, keyword: '' })

async function load() {
  loading.value = true
  try {
    const page = await usersPageApi(query)
    rows.value = page.records
    total.value = page.total
  } finally {
    loading.value = false
  }
}

async function toggle(row: User) {
  await updateUserStatusApi(row.id, row.status === 1 ? 0 : 1)
  ElMessage.success('状态已更新')
  load()
}

onMounted(load)
</script>
