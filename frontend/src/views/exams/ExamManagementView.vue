<template>
  <div class="exam-page">
    <section class="exam-hero">
      <div class="min-w-0">
        <div class="flex flex-wrap items-center gap-2">
          <el-tag effect="dark" type="success">考试中心</el-tag>
          <el-tag effect="plain">命题 / 选题 / 发布</el-tag>
        </div>
        <h1 class="mt-4 text-3xl font-semibold text-slate-950">考试管理</h1>
        <p class="mt-2 max-w-3xl text-sm leading-6 text-slate-600">
          统一管理考试基础信息、考试时间、总分规则和试卷题目。教师可先创建草稿，再进入选题界面按课程、章节、题型和难度配置试卷。
        </p>
      </div>
      <div class="hero-actions">
        <el-button :icon="Refresh" :loading="loading" @click="reloadAll">刷新</el-button>
        <el-button type="primary" :icon="Plus" @click="openCreate">新增考试</el-button>
      </div>
    </section>

    <section class="mt-5 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
      <article v-for="card in overviewCards" :key="card.label" class="exam-metric">
        <div class="flex items-start justify-between gap-3">
          <div>
            <div class="text-sm text-slate-500">{{ card.label }}</div>
            <div class="mt-2 text-3xl font-semibold" :class="card.valueClass">{{ card.value }}</div>
          </div>
          <div class="metric-icon" :class="card.iconClass">
            <component :is="card.icon" class="h-6 w-6" />
          </div>
        </div>
        <div class="mt-3 text-xs leading-5 text-slate-500">{{ card.note }}</div>
      </article>
    </section>

    <section class="mt-5 grid gap-4 2xl:grid-cols-[minmax(0,1fr)_360px]">
      <div class="min-w-0 rounded-md border border-slate-200 bg-white p-5 shadow-sm">
        <div class="mb-5 flex flex-col gap-4 xl:flex-row xl:items-center xl:justify-between">
          <div>
            <h2 class="text-xl font-semibold text-slate-900">考试列表</h2>
            <p class="mt-1 text-sm text-slate-500">共 {{ total }} 场考试，当前第 {{ query.page }} 页。</p>
          </div>
          <div class="flex flex-wrap items-center gap-2">
            <el-input
              v-model="query.keyword"
              clearable
              placeholder="搜索考试名称"
              class="exam-search"
              @keyup.enter="search"
              @clear="search"
            />
            <el-segmented v-model="query.status" :options="statusFilterOptions" @change="search" />
            <el-button :icon="Search" @click="search">查询</el-button>
          </div>
        </div>

        <el-table
          v-if="loading || rows.length > 0"
          v-loading="loading"
          :data="rows"
          class="exam-table"
          style="width: 100%"
          empty-text="暂无考试"
        >
          <el-table-column label="考试" min-width="260">
            <template #default="{ row }">
              <div class="min-w-0">
                <div class="flex min-w-0 items-center gap-2">
                  <span class="truncate text-sm font-semibold text-slate-900">{{ row.name }}</span>
                  <el-tag size="small" effect="plain">{{ paperModeLabel(row.paperMode) }}</el-tag>
                </div>
                <div class="mt-1 line-clamp-2 text-xs leading-5 text-slate-500">
                  {{ row.description || '暂无考试说明' }}
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="时间安排" min-width="210">
            <template #default="{ row }">
              <div class="space-y-1 text-xs leading-5 text-slate-600">
                <div class="flex items-center gap-2">
                  <span class="time-dot bg-emerald-500" />
                  <span>{{ formatDate(row.startTime) }}</span>
                </div>
                <div class="flex items-center gap-2">
                  <span class="time-dot bg-rose-500" />
                  <span>{{ formatDate(row.endTime) }}</span>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="规则" width="180">
            <template #default="{ row }">
              <div class="grid grid-cols-3 gap-2 text-center">
                <div class="mini-stat">
                  <strong>{{ row.durationMinutes }}</strong>
                  <span>分钟</span>
                </div>
                <div class="mini-stat">
                  <strong>{{ row.totalScore }}</strong>
                  <span>总分</span>
                </div>
                <div class="mini-stat">
                  <strong>{{ row.passScore }}</strong>
                  <span>及格</span>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="题量" width="110" align="center">
            <template #default="{ row }">
              <div class="text-lg font-semibold text-slate-900">{{ row.questionCount || 0 }}</div>
              <div class="text-xs text-slate-500">道题</div>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="130">
            <template #default="{ row }">
              <el-tag :type="statusTag(row.status)" effect="plain">{{ statusLabel(row.status) }}</el-tag>
              <div class="mt-2 text-xs text-slate-500">{{ statusHint(row) }}</div>
            </template>
          </el-table-column>
          <el-table-column label="进度" width="150">
            <template #default="{ row }">
              <el-progress :percentage="examProgress(row)" :stroke-width="8" :status="progressStatus(row)" />
              <div class="mt-1 text-xs text-slate-500">{{ progressText(row) }}</div>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="250" fixed="right">
            <template #default="{ row }">
              <div class="exam-action-grid">
                <el-button size="small" :icon="EditPen" @click="openEdit(row)">编辑</el-button>
                <el-button size="small" :icon="MagicStick" :disabled="row.status !== 'DRAFT'" @click="openAutoGenerate(row)">一键组卷</el-button>
                <el-button size="small" :icon="Tickets" :disabled="row.status !== 'DRAFT'" @click="openAssign(row)">选题</el-button>
                <el-button size="small" type="success" :icon="Promotion" :disabled="row.status !== 'DRAFT'" @click="publish(row)">
                  发布
                </el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>

        <EmptyState
          v-else
          title="还没有匹配的考试"
          description="可以切换状态、清空关键词，或新建一场考试草稿。"
          :icon="Files"
        />

        <div v-if="total > 0" class="mt-5 flex justify-end">
          <el-pagination
            layout="total, prev, pager, next, sizes"
            :total="total"
            v-model:current-page="query.page"
            v-model:page-size="query.size"
            :page-sizes="[10, 20, 50]"
            @current-change="load"
            @size-change="load"
          />
        </div>
      </div>

      <aside class="space-y-4">
        <section class="rounded-md border border-slate-200 bg-white p-5 shadow-sm">
          <div class="flex items-center justify-between">
            <h3 class="text-base font-semibold text-slate-900">发布检查</h3>
            <el-tag effect="plain">草稿优先</el-tag>
          </div>
          <div class="mt-4 space-y-3">
            <div v-for="item in publishChecklist" :key="item.label" class="check-row">
              <el-icon :class="item.done ? 'text-emerald-600' : 'text-slate-400'">
                <component :is="item.done ? Select : Warning" />
              </el-icon>
              <div>
                <div class="text-sm font-medium text-slate-800">{{ item.label }}</div>
                <div class="text-xs text-slate-500">{{ item.note }}</div>
              </div>
            </div>
          </div>
        </section>

        <section class="rounded-md border border-slate-200 bg-white p-5 shadow-sm">
          <h3 class="text-base font-semibold text-slate-900">最近考试</h3>
          <div class="mt-4 space-y-3">
            <div v-if="recentExams.length === 0" class="rounded-md border border-dashed border-slate-300 py-8 text-center text-sm text-slate-500">
              暂无考试
            </div>
            <button v-for="exam in recentExams" :key="exam.id" class="recent-exam" type="button" @click="openEdit(exam)">
              <span class="truncate font-medium text-slate-900">{{ exam.name }}</span>
              <span class="text-xs text-slate-500">{{ formatDate(exam.startTime) }}</span>
              <el-tag size="small" :type="statusTag(exam.status)" effect="plain">{{ statusLabel(exam.status) }}</el-tag>
            </button>
          </div>
        </section>
      </aside>
    </section>
    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑考试' : '新增考试'" width="820px" class="exam-form-dialog">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
        <section class="form-section">
          <div class="form-section-title">基础信息</div>
          <el-form-item label="考试名称" prop="name">
            <el-input v-model="form.name" maxlength="80" show-word-limit placeholder="例如：计算机网络期末考试" />
          </el-form-item>
          <el-form-item label="考试说明">
            <el-input
              v-model="form.description"
              type="textarea"
              :rows="3"
              maxlength="300"
              show-word-limit
              placeholder="填写考试范围、注意事项或适用班级"
            />
          </el-form-item>
        </section>

        <section class="form-section">
          <div class="form-section-title">规则配置</div>
          <div class="grid gap-3 md:grid-cols-3">
            <el-form-item label="考试时长" prop="durationMinutes">
              <el-input-number v-model="form.durationMinutes" :min="1" :max="300" class="w-full" />
            </el-form-item>
            <el-form-item label="目标总分" prop="totalScore">
              <el-input-number v-model="form.totalScore" :min="1" :max="300" class="w-full" />
            </el-form-item>
            <el-form-item label="及格分" prop="passScore">
              <el-input-number v-model="form.passScore" :min="0" :max="form.totalScore || 300" class="w-full" />
            </el-form-item>
          </div>
          <div class="grid gap-3 md:grid-cols-2">
            <el-form-item label="开始时间" prop="startTime">
              <el-date-picker v-model="form.startTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" class="w-full" />
            </el-form-item>
            <el-form-item label="结束时间" prop="endTime">
              <el-date-picker v-model="form.endTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" class="w-full" />
            </el-form-item>
          </div>
        </section>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存考试</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="autoGenerateVisible" title="一键组卷" width="760px" append-to-body>
      <div v-if="autoGeneratingExam" class="space-y-4">
        <div class="grid gap-3 md:grid-cols-4">
          <div class="rounded-md border border-slate-200 bg-slate-50 p-4">
            <div class="text-sm text-slate-500">考试</div>
            <div class="mt-1 text-base font-semibold text-slate-900">{{ autoGeneratingExam.name }}</div>
          </div>
          <div class="rounded-md border border-slate-200 bg-slate-50 p-4">
            <div class="text-sm text-slate-500">目标总分</div>
            <div class="mt-1 text-base font-semibold text-slate-900">{{ autoTargetScore }}</div>
          </div>
          <div class="rounded-md border border-slate-200 bg-slate-50 p-4">
            <div class="text-sm text-slate-500">计划题量</div>
            <div class="mt-1 text-base font-semibold text-slate-900">{{ autoTotalCount }} 题</div>
          </div>
          <div class="rounded-md border border-slate-200 bg-slate-50 p-4">
            <div class="text-sm text-slate-500">当前配置总分</div>
            <div class="mt-1 text-base font-semibold" :class="autoScoreStatusClass">{{ autoConfiguredTotalScore }}</div>
          </div>
        </div>

        <el-alert
          :title="autoScoreMatched ? '当前题型分值配置与考试总分一致，生成试卷后将按这里设置的分值作为每题实际得分。' : `当前配置总分与考试总分相差 ${Math.abs(autoScoreGap)} 分，请先调整各题型分值。`"
          :type="autoScoreMatched ? 'success' : 'warning'"
          :closable="false"
          show-icon
        />

        <div class="grid gap-3 md:grid-cols-3">
          <el-form-item label="题库范围" label-position="top">
            <el-select v-model="autoForm.bankType" clearable placeholder="默认使用可见题库" class="w-full" @change="handleAutoBankTypeChange">
              <el-option label="系统公共题库" value="PUBLIC" />
              <el-option label="我的私有题库" value="PRIVATE" />
            </el-select>
          </el-form-item>
          <el-form-item label="课程" label-position="top">
            <el-select v-model="autoForm.subject" filterable placeholder="请选择课程" class="w-full" @change="handleAutoSubjectChange">
              <el-option v-for="item in autoCategories" :key="item.subject" :label="item.subject" :value="item.subject" />
            </el-select>
          </el-form-item>
          <el-form-item label="组卷难度" label-position="top">
            <el-select v-model="autoForm.difficultyMode" placeholder="请选择组卷难度" class="w-full">
              <el-option
                v-for="item in autoDifficultyModes"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              >
                <div class="flex items-center justify-between gap-3">
                  <span>{{ item.label }}</span>
                  <span class="text-xs text-slate-400">{{ item.note }}</span>
                </div>
              </el-option>
            </el-select>
          </el-form-item>
        </div>

        <el-form-item label="章节范围" label-position="top">
          <el-select v-model="autoForm.chapters" multiple collapse-tags collapse-tags-tooltip clearable placeholder="不选则从该课程全部章节抽题" class="w-full">
            <el-option v-for="item in autoCurrentChapters" :key="item.chapter" :label="`${item.chapter}（${item.count}）`" :value="item.chapter" />
          </el-select>
        </el-form-item>

        <div class="rounded-md border border-sky-100 bg-sky-50/70 px-4 py-3 text-sm text-slate-600">
          <span class="font-medium text-slate-800">{{ autoDifficultyLabel(autoForm.difficultyMode) }}</span>
          <span class="ml-2">{{ autoDifficultyDescription(autoForm.difficultyMode) }}</span>
        </div>

        <div class="rounded-md border border-slate-200">
          <div class="grid grid-cols-[1.2fr_1fr_1fr_1fr] border-b border-slate-200 bg-slate-50 px-4 py-3 text-sm font-medium text-slate-600">
            <div>题型</div>
            <div>数量</div>
            <div>每题分值</div>
            <div>小计</div>
          </div>
          <div class="divide-y divide-slate-200">
            <div class="grid grid-cols-[1.2fr_1fr_1fr_1fr] items-center px-4 py-3">
              <div class="text-sm font-medium text-slate-800">单选题</div>
              <el-input-number v-model="autoForm.singleCount" :min="0" :max="50" class="w-full" />
              <el-input-number v-model="autoForm.singleScore" :min="0" :step="0.5" class="w-full" />
              <div class="text-sm font-semibold text-slate-900">{{ Number((Number(autoForm.singleCount || 0) * Number(autoForm.singleScore || 0)).toFixed(1)) }}</div>
            </div>
            <div class="grid grid-cols-[1.2fr_1fr_1fr_1fr] items-center px-4 py-3">
              <div class="text-sm font-medium text-slate-800">多选题</div>
              <el-input-number v-model="autoForm.multipleCount" :min="0" :max="50" class="w-full" />
              <el-input-number v-model="autoForm.multipleScore" :min="0" :step="0.5" class="w-full" />
              <div class="text-sm font-semibold text-slate-900">{{ Number((Number(autoForm.multipleCount || 0) * Number(autoForm.multipleScore || 0)).toFixed(1)) }}</div>
            </div>
            <div class="grid grid-cols-[1.2fr_1fr_1fr_1fr] items-center px-4 py-3">
              <div class="text-sm font-medium text-slate-800">判断题</div>
              <el-input-number v-model="autoForm.judgeCount" :min="0" :max="50" class="w-full" />
              <el-input-number v-model="autoForm.judgeScore" :min="0" :step="0.5" class="w-full" />
              <div class="text-sm font-semibold text-slate-900">{{ Number((Number(autoForm.judgeCount || 0) * Number(autoForm.judgeScore || 0)).toFixed(1)) }}</div>
            </div>
            <div class="grid grid-cols-[1.2fr_1fr_1fr_1fr] items-center px-4 py-3">
              <div class="text-sm font-medium text-slate-800">填空题</div>
              <el-input-number v-model="autoForm.fillBlankCount" :min="0" :max="50" class="w-full" />
              <el-input-number v-model="autoForm.fillBlankScore" :min="0" :step="0.5" class="w-full" />
              <div class="text-sm font-semibold text-slate-900">{{ Number((Number(autoForm.fillBlankCount || 0) * Number(autoForm.fillBlankScore || 0)).toFixed(1)) }}</div>
            </div>
            <div class="grid grid-cols-[1.2fr_1fr_1fr_1fr] items-center px-4 py-3">
              <div class="text-sm font-medium text-slate-800">简答题</div>
              <el-input-number v-model="autoForm.shortAnswerCount" :min="0" :max="50" class="w-full" />
              <el-input-number v-model="autoForm.shortAnswerScore" :min="0" :step="0.5" class="w-full" />
              <div class="text-sm font-semibold text-slate-900">{{ Number((Number(autoForm.shortAnswerCount || 0) * Number(autoForm.shortAnswerScore || 0)).toFixed(1)) }}</div>
            </div>
          </div>
        </div>

        <div class="grid gap-3 md:grid-cols-3">
          <div class="rounded-md border border-slate-200 bg-slate-50 p-4">
            <div class="text-sm text-slate-500">考试总分</div>
            <div class="mt-1 text-base font-semibold text-slate-900">{{ autoTargetScore }}</div>
          </div>
          <div class="rounded-md border border-slate-200 bg-slate-50 p-4">
            <div class="text-sm text-slate-500">当前配置总分</div>
            <div class="mt-1 text-base font-semibold" :class="autoScoreStatusClass">{{ autoConfiguredTotalScore }}</div>
          </div>
          <div class="rounded-md border border-slate-200 bg-slate-50 p-4">
            <div class="text-sm text-slate-500">分差</div>
            <div class="mt-1 text-base font-semibold" :class="autoScoreStatusClass">
              {{ autoScoreGap > 0 ? `还差 ${autoScoreGap}` : autoScoreGap < 0 ? `超出 ${Math.abs(autoScoreGap)}` : '已匹配' }}
            </div>
          </div>
        </div>
      </div>

      <template #footer>
        <el-button :disabled="autoGenerating" @click="autoGenerateVisible = false">取消</el-button>
        <el-button type="primary" :icon="MagicStick" :loading="autoGenerating" :disabled="!autoScoreMatched || autoTotalCount <= 0" @click="submitAutoGenerate">开始组卷</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="assignVisible"
      append-to-body
      class="exam-pick-dialog"
      title="配置考试题目"
      width="92vw"
      top="4vh"
      :close-on-click-modal="false"
      @closed="handleAssignClosed"
    >
      <div v-if="assigningExam" class="assign-shell">
        <section class="assign-summary">
          <div class="summary-card">
            <span>考试</span>
            <strong>{{ assigningExam.name }}</strong>
          </div>
          <div class="summary-card">
            <span>时长</span>
            <strong>{{ assigningExam.durationMinutes }} 分钟</strong>
          </div>
          <div class="summary-card">
            <span>目标总分</span>
            <strong>{{ assigningExam.totalScore }}</strong>
          </div>
          <div class="summary-card">
            <span>已选总分 / 题量</span>
            <strong :class="scoreStatusClass">{{ selectedTotalScore }} / {{ selectedQuestions.length }} 题</strong>
          </div>
        </section>

        <section class="assign-body">
          <div class="question-pool">
            <div class="filter-grid">
              <el-input v-model="questionQuery.keyword" clearable placeholder="搜索题干" @keyup.enter="searchQuestions" @clear="searchQuestions" />
              <el-select v-model="questionQuery.bankType" clearable placeholder="题库范围" @change="handleQuestionBankChange">
                <el-option label="系统公共题库" value="PUBLIC" />
                <el-option label="我的私有题库" value="PRIVATE" />
              </el-select>
              <el-select v-model="questionQuery.subject" clearable filterable placeholder="课程" @change="handleSubjectChange">
                <el-option v-for="item in categories" :key="item.subject" :label="item.subject" :value="item.subject" />
              </el-select>
              <el-select v-model="questionQuery.chapter" clearable filterable placeholder="章节" @change="searchQuestions">
                <el-option v-for="item in currentChapters" :key="item.chapter" :label="`${item.chapter}（${item.count}）`" :value="item.chapter" />
              </el-select>
              <el-select v-model="questionQuery.type" clearable placeholder="题型" @change="searchQuestions">
                <el-option v-for="item in questionTypes" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
              <el-select v-model="questionQuery.difficulty" clearable placeholder="难度" @change="searchQuestions">
                <el-option label="简单" value="EASY" />
                <el-option label="中等" value="MEDIUM" />
                <el-option label="困难" value="HARD" />
              </el-select>
            </div>

            <div class="mb-3 flex flex-wrap items-center justify-between gap-2">
              <div class="text-sm text-slate-500">题库结果：{{ questionTotal }} 道，默认每页 20 道。</div>
              <div class="flex gap-2">
                <el-button :icon="Refresh" @click="resetQuestionFilters">重置筛选</el-button>
                <el-button type="primary" :icon="Search" @click="searchQuestions">查询</el-button>
              </div>
            </div>

            <div v-if="questionPreview" class="question-preview-card">
              <div class="flex flex-wrap items-start justify-between gap-3">
                <div class="min-w-0 flex-1">
                  <div class="flex flex-wrap items-center gap-2">
                    <el-tag size="small" effect="dark" type="info">题目详情</el-tag>
                    <el-tag size="small" effect="plain">{{ typeLabel(questionPreview.type) }}</el-tag>
                    <el-tag size="small" :type="difficultyTag(questionPreview.difficulty)" effect="plain">
                      {{ difficultyLabel(questionPreview.difficulty) }}
                    </el-tag>
                    <el-tag v-if="questionPreview.subject" size="small" effect="plain">{{ questionPreview.subject }}</el-tag>
                    <el-tag v-if="questionPreview.chapter" size="small" effect="plain">{{ questionPreview.chapter }}</el-tag>
                  </div>
                  <div class="mt-3 whitespace-pre-wrap text-sm leading-6 text-slate-800">
                    {{ questionPreview.stem }}
                  </div>
                </div>
                <div class="preview-score-box">
                  <span>默认分</span>
                  <strong>{{ questionPreview.score }}</strong>
                </div>
              </div>

              <div v-if="questionPreview.options?.length" class="mt-4 grid gap-2">
                <div
                  v-for="option in questionPreview.options"
                  :key="`${questionPreview.id}-${option.label}`"
                  class="preview-option"
                  :class="option.correct ? 'is-correct' : ''"
                >
                  <span class="preview-option-label">{{ option.label }}</span>
                  <span class="min-w-0 flex-1">{{ option.content }}</span>
                  <el-tag v-if="option.correct" size="small" type="success" effect="plain">正确项</el-tag>
                </div>
              </div>

              <div class="mt-4 grid gap-3 xl:grid-cols-2">
                <div class="preview-block">
                  <div class="preview-block-title">参考答案</div>
                  <div class="whitespace-pre-wrap text-sm leading-6 text-slate-700">
                    {{ formatQuestionAnswer(questionPreview) }}
                  </div>
                </div>
                <div class="preview-block">
                  <div class="preview-block-title">解析</div>
                  <div class="whitespace-pre-wrap text-sm leading-6 text-slate-700">
                    {{ questionPreview.analysis || '暂无解析' }}
                  </div>
                </div>
              </div>
            </div>

            <el-table
              v-loading="questionLoading"
              :data="questionRows"
              height="420"
              row-key="id"
              highlight-current-row
              class="w-full rounded-md border border-slate-200"
              @row-click="selectQuestionPreview"
            >
              <el-table-column prop="stem" label="题干" min-width="320" show-overflow-tooltip>
                <template #default="{ row }">
                  <button type="button" class="question-stem-button" @click.stop="selectQuestionPreview(row)">
                    {{ row.stem }}
                  </button>
                </template>
              </el-table-column>
              <el-table-column label="题库" width="120">
                <template #default="{ row }">
                  <el-tag :type="bankTypeTag(row.bankType)" effect="plain">{{ bankTypeLabel(row.bankType) }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="subject" label="课程" width="130" />
              <el-table-column prop="chapter" label="章节" width="140" show-overflow-tooltip />
              <el-table-column prop="type" label="题型" width="100">
                <template #default="{ row }">{{ typeLabel(row.type) }}</template>
              </el-table-column>
              <el-table-column prop="difficulty" label="难度" width="90">
                <template #default="{ row }">
                  <el-tag :type="difficultyTag(row.difficulty)" effect="plain">{{ difficultyLabel(row.difficulty) }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="score" label="默认分" width="90" />
              <el-table-column label="操作" width="120" fixed="right">
                <template #default="{ row }">
                  <el-button v-if="!selectedIdSet.has(row.id)" size="small" type="primary" link @click.stop="addQuestion(row)">加入</el-button>
                  <el-tag v-else type="success" effect="plain">已选</el-tag>
                </template>
              </el-table-column>
            </el-table>

            <div class="mt-4 flex justify-end">
              <el-pagination
                layout="total, prev, pager, next, sizes"
                :total="questionTotal"
                v-model:current-page="questionQuery.page"
                v-model:page-size="questionQuery.size"
                :page-sizes="[20, 40, 60, 100]"
                @current-change="loadQuestions"
                @size-change="loadQuestions"
              />
            </div>
          </div>

          <aside class="selected-panel">
            <div class="mb-4 flex items-start justify-between gap-3">
              <div>
                <div class="font-semibold text-slate-900">已选试题</div>
                <div class="mt-1 text-xs text-slate-500">保存后会按当前题目顺序和分值生成试卷。</div>
              </div>
              <el-button text type="danger" :disabled="selectedQuestions.length === 0" @click="clearSelected">清空</el-button>
            </div>

            <div class="score-box">
              <div class="flex items-center justify-between text-sm">
                <span>目标总分</span>
                <strong>{{ assigningExam.totalScore }}</strong>
              </div>
              <div class="mt-2 flex items-center justify-between text-sm">
                <span>已选总分</span>
                <strong :class="scoreStatusClass">{{ selectedTotalScore }}</strong>
              </div>
              <el-progress class="mt-3" :percentage="scorePercent" :status="scoreProgressStatus" />
            </div>

            <el-scrollbar height="520px">
              <div v-if="selectedQuestions.length === 0" class="selected-empty">从左侧题库加入试题</div>
              <div v-else class="space-y-3">
                <article v-for="(item, index) in selectedQuestions" :key="item.id" class="selected-card">
                  <div class="mb-2 flex items-start justify-between gap-2">
                    <div class="line-clamp-2 text-sm font-medium leading-5 text-slate-800">
                      {{ index + 1 }}. {{ item.stem }}
                    </div>
                    <el-button :icon="Delete" circle size="small" aria-label="移除题目" @click="removeSelected(item.id)" />
                  </div>
                  <div class="mb-3 flex flex-wrap gap-1">
                    <el-tag size="small" effect="plain">{{ typeLabel(item.type) }}</el-tag>
                    <el-tag size="small" :type="difficultyTag(item.difficulty)" effect="plain">{{ difficultyLabel(item.difficulty) }}</el-tag>
                    <el-tag v-if="item.chapter" size="small" effect="plain">{{ item.chapter }}</el-tag>
                  </div>
                  <div class="flex items-center justify-between">
                    <span class="text-xs text-slate-500">本题分值</span>
                    <el-input-number v-model="item.assignedScore" :min="0.5" :step="0.5" size="small" />
                  </div>
                </article>
              </div>
            </el-scrollbar>
          </aside>
        </section>

        <div class="assign-footer in-dialog-action">
          <div class="text-sm text-slate-500">
            已选 {{ selectedQuestions.length }} 题，合计
            <span :class="scoreStatusClass">{{ selectedTotalScore }}</span>
            分
          </div>
          <div class="flex gap-2">
            <el-button :disabled="saving" @click.stop="closeAssignDialog">取消</el-button>
            <el-button type="primary" :loading="saving" @click.stop="saveAssign">
              保存组卷
            </el-button>
          </div>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  Collection,
  DataAnalysis,
  Delete,
  EditPen,
  Files,
  MagicStick,
  Plus,
  Promotion,
  Refresh,
  Search,
  Select,
  Tickets,
  TrendCharts,
  Warning
} from '@element-plus/icons-vue'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  autoGenerateExamApi,
  assignExamQuestionsApi,
  createExamApi,
  examQuestionsApi,
  examsPageApi,
  publishExamApi,
  updateExamApi,
  type AutoGenerateExamPayload,
  type ExamPayload
} from '../../api/exams'
import { questionCategoriesApi, questionsPageApi } from '../../api/questions'
import EmptyState from '../../components/EmptyState.vue'
import type { Exam, ExamQuestion, Question, QuestionSubjectCategory, QuestionType } from '../../types/api'
interface SelectedQuestion extends Question {
  assignedScore: number
}

interface AutoGenerateForm extends AutoGenerateExamPayload {}
type AutoDifficultyMode = NonNullable<AutoGenerateExamPayload['difficultyMode']>

type ProgressStatus = 'success' | 'exception' | 'warning' | undefined

const questionTypes: Array<{ label: string; value: QuestionType }> = [
  { label: '单选题', value: 'SINGLE' },
  { label: '多选题', value: 'MULTIPLE' },
  { label: '判断题', value: 'JUDGE' },
  { label: '填空题', value: 'FILL_BLANK' },
  { label: '简答题', value: 'SHORT_ANSWER' }
]

const autoDifficultyModes: Array<{ label: string; value: AutoDifficultyMode; note: string }> = [
  { label: '均衡', value: 'BALANCED', note: '简单 / 中等 / 困难混合抽题' },
  { label: '简单', value: 'EASY', note: '优先抽取简单题' },
  { label: '中等', value: 'MEDIUM', note: '以中等难度题为主' },
  { label: '困难', value: 'HARD', note: '优先抽取困难题' }
]

const rows = ref<Exam[]>([])
const overviewRows = ref<Exam[]>([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const autoGenerating = ref(false)
const dialogVisible = ref(false)
const autoGenerateVisible = ref(false)
const assignVisible = ref(false)
const editingId = ref<number | null>(null)
const autoGeneratingExam = ref<Exam | null>(null)
const assigningExam = ref<Exam | null>(null)
const formRef = ref<FormInstance>()
const categories = ref<QuestionSubjectCategory[]>([])
const autoCategories = ref<QuestionSubjectCategory[]>([])
const questionRows = ref<Question[]>([])
const questionTotal = ref(0)
const questionLoading = ref(false)
const questionPreview = ref<Question | null>(null)
const selectedQuestions = ref<SelectedQuestion[]>([])
const query = reactive({ page: 1, size: 10, keyword: '', status: '' })
const questionQuery = reactive({ page: 1, size: 20, keyword: '', subject: '', chapter: '', type: '', difficulty: '', bankType: '' })
const form = reactive<ExamPayload>(defaultForm())
const autoForm = reactive<AutoGenerateForm>(defaultAutoGenerateForm())

const rules: FormRules = {
  name: [{ required: true, message: '请输入考试名称', trigger: 'blur' }],
  durationMinutes: [{ required: true, message: '请输入考试时长', trigger: 'change' }],
  totalScore: [{ required: true, message: '请输入目标总分', trigger: 'change' }],
  passScore: [
    { required: true, message: '请输入及格分', trigger: 'change' },
    { validator: validatePassScore, trigger: 'change' }
  ],
  startTime: [{ required: true, message: '请选择开始时间', trigger: 'change' }],
  endTime: [
    { required: true, message: '请选择结束时间', trigger: 'change' },
    { validator: validateEndTime, trigger: 'change' }
  ]
}

const currentChapters = computed(() => categories.value.find(item => item.subject === questionQuery.subject)?.chapters || [])
const autoCurrentChapters = computed(() => autoCategories.value.find(item => item.subject === autoForm.subject)?.chapters || [])
const autoTotalCount = computed(() =>
  Number(autoForm.singleCount || 0)
  + Number(autoForm.multipleCount || 0)
  + Number(autoForm.judgeCount || 0)
  + Number(autoForm.fillBlankCount || 0)
  + Number(autoForm.shortAnswerCount || 0)
)
const autoConfiguredTotalScore = computed(() =>
  Number(
    (
      Number(autoForm.singleCount || 0) * Number(autoForm.singleScore || 0)
      + Number(autoForm.multipleCount || 0) * Number(autoForm.multipleScore || 0)
      + Number(autoForm.judgeCount || 0) * Number(autoForm.judgeScore || 0)
      + Number(autoForm.fillBlankCount || 0) * Number(autoForm.fillBlankScore || 0)
      + Number(autoForm.shortAnswerCount || 0) * Number(autoForm.shortAnswerScore || 0)
    ).toFixed(1)
  )
)
const autoTargetScore = computed(() => Number(autoGeneratingExam.value?.totalScore || 0))
const autoScoreGap = computed(() => Number((autoTargetScore.value - autoConfiguredTotalScore.value).toFixed(1)))
const autoScoreMatched = computed(() => autoTargetScore.value > 0 && Math.abs(autoScoreGap.value) < 0.0001)
const autoScoreStatusClass = computed(() => {
  if (autoScoreMatched.value) return 'text-emerald-700'
  if (autoScoreGap.value > 0) return 'text-amber-600'
  return 'text-red-600'
})
const selectedIdSet = computed(() => new Set(selectedQuestions.value.map(item => item.id)))
const selectedTotalScore = computed(() => Number(selectedQuestions.value.reduce((sum, item) => sum + Number(item.assignedScore || 0), 0).toFixed(1)))
const targetScore = computed(() => Number(assigningExam.value?.totalScore || 0))
const scorePercent = computed(() => {
  if (targetScore.value <= 0) return selectedQuestions.value.length > 0 ? 100 : 0
  return Math.min(100, Math.round((selectedTotalScore.value / targetScore.value) * 100))
})
const scoreProgressStatus = computed<ProgressStatus>(() => {
  if (targetScore.value <= 0) return undefined
  if (selectedTotalScore.value === targetScore.value) return 'success'
  if (selectedTotalScore.value > targetScore.value) return 'exception'
  return undefined
})
const scoreStatusClass = computed(() => {
  if (targetScore.value <= 0) return 'text-teal-700'
  if (selectedTotalScore.value === targetScore.value) return 'text-emerald-700'
  if (selectedTotalScore.value > targetScore.value) return 'text-red-600'
  return 'text-amber-600'
})

const draftCount = computed(() => overviewRows.value.filter(item => item.status === 'DRAFT').length)
const publishedCount = computed(() => overviewRows.value.filter(item => item.status === 'PUBLISHED').length)
const endedCount = computed(() => overviewRows.value.filter(item => item.status === 'ENDED').length)
const configuredQuestionCount = computed(() => overviewRows.value.reduce((sum, item) => sum + Number(item.questionCount || 0), 0))
const recentExams = computed(() => [...overviewRows.value].sort((a, b) => toTime(b.createdAt || b.startTime) - toTime(a.createdAt || a.startTime)).slice(0, 5))

const overviewCards = computed(() => [
  { label: '考试总数', value: overviewRows.value.length, note: '包含草稿、已发布和已结束考试', icon: Files, iconClass: 'bg-blue-50 text-blue-700', valueClass: 'text-blue-700' },
  { label: '待发布草稿', value: draftCount.value, note: '需要完成题目配置后再发布', icon: Collection, iconClass: 'bg-amber-50 text-amber-700', valueClass: 'text-amber-700' },
  { label: '已发布考试', value: publishedCount.value, note: '学生端可看到并参加的考试', icon: DataAnalysis, iconClass: 'bg-emerald-50 text-emerald-700', valueClass: 'text-emerald-700' },
  { label: '已配置题量', value: configuredQuestionCount.value, note: `已结束 ${endedCount.value} 场，可进入统计分析查看成绩`, icon: TrendCharts, iconClass: 'bg-slate-100 text-slate-700', valueClass: 'text-slate-900' }
])

const statusFilterOptions = computed(() => [
  { label: `全部 ${overviewRows.value.length}`, value: '' },
  { label: `草稿 ${draftCount.value}`, value: 'DRAFT' },
  { label: `已发布 ${publishedCount.value}`, value: 'PUBLISHED' },
  { label: `已结束 ${endedCount.value}`, value: 'ENDED' }
])

const publishChecklist = computed(() => {
  const draftWithQuestions = overviewRows.value.some(item => item.status === 'DRAFT' && Number(item.questionCount || 0) > 0)
  const draftWithoutQuestions = overviewRows.value.some(item => item.status === 'DRAFT' && Number(item.questionCount || 0) === 0)
  const hasPublished = publishedCount.value > 0
  return [
    { label: '基础信息完整', note: '考试名称、时间、时长、总分与及格分均需填写', done: overviewRows.value.length > 0 },
    { label: '草稿已配置题目', note: draftWithQuestions ? '已有草稿完成选题，可发布' : '进入选题界面添加试题', done: draftWithQuestions },
    { label: '避免空试卷发布', note: draftWithoutQuestions ? '存在未配置题目的草稿' : '草稿题量状态正常', done: !draftWithoutQuestions },
    { label: '学生端可参加', note: hasPublished ? '已有考试发布到学生端' : '发布后学生端才会展示考试', done: hasPublished }
  ]
})
function defaultForm(): ExamPayload {
  return {
    name: '',
    description: '',
    durationMinutes: 60,
    startTime: '2026-01-01T00:00:00',
    endTime: '2026-12-31T23:59:59',
    totalScore: 100,
    passScore: 60,
    paperMode: 'MANUAL'
  }
}

function defaultAutoGenerateForm(): AutoGenerateForm {
  return {
    subject: '',
    bankType: '',
    difficultyMode: 'BALANCED',
    chapters: [],
    singleCount: 5,
    singleScore: 2,
    multipleCount: 3,
    multipleScore: 4,
    judgeCount: 3,
    judgeScore: 2,
    fillBlankCount: 2,
    fillBlankScore: 5,
    shortAnswerCount: 1,
    shortAnswerScore: 10
  }
}

function validatePassScore(_: unknown, value: unknown, callback: (error?: Error) => void) {
  if (Number(value) > Number(form.totalScore || 0)) callback(new Error('及格分不能大于目标总分'))
  else callback()
}

function validateEndTime(_: unknown, value: unknown, callback: (error?: Error) => void) {
  const start = toTime(form.startTime)
  const end = toTime(String(value || ''))
  if (start && end && end <= start) callback(new Error('结束时间必须晚于开始时间'))
  else callback()
}

function resetForm(exam?: Exam) {
  Object.assign(
    form,
    exam
      ? {
          name: exam.name,
          description: exam.description || '',
          durationMinutes: exam.durationMinutes,
          startTime: normalizeTime(exam.startTime),
          endTime: normalizeTime(exam.endTime),
          totalScore: exam.totalScore,
          passScore: exam.passScore,
          paperMode: exam.paperMode || 'MANUAL'
        }
      : defaultForm()
  )
}

function normalizeTime(value: string) {
  return value?.replace(' ', 'T')
}

function toTime(value?: string) {
  if (!value) return 0
  const normalized = value.replace(' ', 'T')
  const time = new Date(normalized).getTime()
  return Number.isNaN(time) ? 0 : time
}

function formatDate(value?: string) {
  if (!value) return '-'
  return value.replace('T', ' ').slice(0, 16)
}

function statusLabel(status: string) {
  const map: Record<string, string> = { DRAFT: '草稿', PUBLISHED: '已发布', ENDED: '已结束' }
  return map[status] || status
}

function statusTag(status: string) {
  if (status === 'PUBLISHED') return 'success'
  if (status === 'ENDED') return 'info'
  return 'warning'
}

function statusHint(row: Exam) {
  if (row.status === 'DRAFT') return row.questionCount > 0 ? '可发布' : '待选题'
  if (row.status === 'PUBLISHED') return '学生可参加'
  return '可统计'
}

function paperModeLabel(mode?: string) {
  return mode === 'RANDOM' ? '随机组卷' : '手动组卷'
}

function typeLabel(type: QuestionType) {
  return questionTypes.find(item => item.value === type)?.label || type
}

function difficultyLabel(difficulty: string) {
  const map: Record<string, string> = { EASY: '简单', MEDIUM: '中等', HARD: '困难' }
  return map[difficulty] || difficulty
}

function difficultyTag(difficulty: string) {
  if (difficulty === 'EASY') return 'success'
  if (difficulty === 'HARD') return 'danger'
  return 'warning'
}

function autoDifficultyLabel(mode?: string) {
  return autoDifficultyModes.find(item => item.value === mode)?.label || '均衡'
}

function autoDifficultyDescription(mode?: string) {
  const current = autoDifficultyModes.find(item => item.value === mode)
  return current?.note || '简单 / 中等 / 困难混合抽题'
}

function bankTypeLabel(bankType?: string) {
  return bankType === 'PRIVATE' ? '我的私有' : '系统公共'
}

function bankTypeTag(bankType?: string) {
  return bankType === 'PRIVATE' ? 'warning' : 'success'
}

function examProgress(row: Exam) {
  if (row.status === 'DRAFT') return 0
  if (row.status === 'ENDED') return 100
  const start = toTime(row.startTime)
  const end = toTime(row.endTime)
  const now = Date.now()
  if (!start || !end || end <= start) return 0
  if (now <= start) return 5
  if (now >= end) return 100
  return Math.max(5, Math.min(99, Math.round(((now - start) / (end - start)) * 100)))
}

function progressStatus(row: Exam): ProgressStatus {
  if (row.status === 'ENDED') return 'success'
  return undefined
}

function progressText(row: Exam) {
  if (row.status === 'DRAFT') return '未发布'
  const now = Date.now()
  if (toTime(row.startTime) > now) return '未开始'
  if (toTime(row.endTime) < now || row.status === 'ENDED') return '已结束'
  return '进行中'
}

async function load() {
  loading.value = true
  try {
    const page = await examsPageApi(query)
    rows.value = page.records
    total.value = page.total
  } finally {
    loading.value = false
  }
}

async function loadOverview() {
  const page = await examsPageApi({ page: 1, size: 100 })
  overviewRows.value = page.records
}

async function reloadAll() {
  await Promise.all([loadOverview(), load()])
}

function search() {
  query.page = 1
  load()
}

async function loadCategories() {
  categories.value = await questionCategoriesApi(questionQuery.bankType)
}

async function loadAutoCategories(bankType?: string) {
  autoCategories.value = await questionCategoriesApi(bankType)
}

function resetAutoGenerateForm(row?: Exam) {
  Object.assign(autoForm, defaultAutoGenerateForm())
  autoForm.subject = row ? inferSubject(row) : ''
  autoForm.chapters = []
}

function openCreate() {
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}

function openEdit(row: Exam) {
  editingId.value = row.id
  resetForm(row)
  dialogVisible.value = true
}

async function save() {
  await formRef.value?.validate()
  saving.value = true
  try {
    if (editingId.value) await updateExamApi(editingId.value, form)
    else await createExamApi(form)
    ElMessage.success('考试已保存')
    dialogVisible.value = false
    await reloadAll()
  } finally {
    saving.value = false
  }
}

async function openAutoGenerate(row: Exam) {
  if (row.status !== 'DRAFT') {
    ElMessage.warning('只有草稿状态的考试可以自动组卷')
    return
  }
  autoGeneratingExam.value = row
  resetAutoGenerateForm(row)
  await loadAutoCategories(autoForm.bankType)
  if (!autoForm.subject && autoCategories.value.length > 0) {
    autoForm.subject = autoCategories.value[0].subject
  }
  autoGenerateVisible.value = true
}

async function handleAutoBankTypeChange() {
  autoForm.subject = ''
  autoForm.chapters = []
  await loadAutoCategories(autoForm.bankType)
  if (autoCategories.value.length > 0) {
    autoForm.subject = autoCategories.value[0].subject
  }
}

function handleAutoSubjectChange() {
  autoForm.chapters = []
}

async function submitAutoGenerate() {
  if (!autoGeneratingExam.value) {
    ElMessage.warning('当前考试信息缺失，请重新打开自动组卷')
    return
  }
  if (!autoForm.subject) {
    ElMessage.warning('请选择课程')
    return
  }
  if (autoTotalCount.value <= 0) {
    ElMessage.warning('请至少设置一种题型数量')
    return
  }
  if (!autoScoreMatched.value) {
    ElMessage.warning('当前配置总分与考试总分不一致，请先调整各题型分值')
    return
  }

  autoGenerating.value = true
  try {
    const exam = await autoGenerateExamApi(autoGeneratingExam.value.id, {
      subject: autoForm.subject,
      bankType: autoForm.bankType || '',
      difficultyMode: autoForm.difficultyMode || 'BALANCED',
      chapters: [...(autoForm.chapters || [])],
      singleCount: Number(autoForm.singleCount || 0),
      singleScore: Number(autoForm.singleScore || 0),
      multipleCount: Number(autoForm.multipleCount || 0),
      multipleScore: Number(autoForm.multipleScore || 0),
      judgeCount: Number(autoForm.judgeCount || 0),
      judgeScore: Number(autoForm.judgeScore || 0),
      fillBlankCount: Number(autoForm.fillBlankCount || 0),
      fillBlankScore: Number(autoForm.fillBlankScore || 0),
      shortAnswerCount: Number(autoForm.shortAnswerCount || 0),
      shortAnswerScore: Number(autoForm.shortAnswerScore || 0)
    })
    ElMessage.success(`自动组卷完成，已生成 ${exam.questionCount || autoTotalCount.value} 道题`)
    autoGenerateVisible.value = false
    await reloadAll()
  } finally {
    autoGenerating.value = false
  }
}

async function openAssign(row: Exam) {
  if (row.status !== 'DRAFT') {
    ElMessage.warning('只有草稿状态的考试可以选题')
    return
  }
  assigningExam.value = row
  assignVisible.value = true
  questionQuery.page = 1
  questionQuery.size = 20
  questionQuery.keyword = ''
  questionQuery.type = ''
  questionQuery.difficulty = ''
  questionQuery.bankType = ''
  questionQuery.subject = inferSubject(row)
  questionQuery.chapter = ''
  questionPreview.value = null
  await Promise.all([loadCategories(), loadAssignedQuestions(row.id), loadQuestions()])
}

function inferSubject(row: Exam) {
  const source = `${row.name || ''} ${row.description || ''}`
  const matched = categories.value.find(item => source.includes(item.subject))
  return matched?.subject || ''
}

async function loadAssignedQuestions(examId: number) {
  const items = await examQuestionsApi(examId)
  selectedQuestions.value = items.map(toSelectedQuestion)
}

function toSelectedQuestion(item: ExamQuestion): SelectedQuestion {
  return {
    id: item.questionId,
    stem: item.stem,
    type: item.type,
    subject: item.subject,
    chapter: item.chapter,
    difficulty: item.difficulty,
    score: item.defaultScore || item.score,
    analysis: '',
    answerJson: '',
    tagsJson: '[]',
    options: [],
    assignedScore: item.score || item.defaultScore || 1
  }
}

async function loadQuestions() {
  questionLoading.value = true
  try {
    const page = await questionsPageApi(questionQuery)
    questionRows.value = page.records
    questionTotal.value = page.total
    questionPreview.value = page.records.find(item => item.id === questionPreview.value?.id) || page.records[0] || null
  } finally {
    questionLoading.value = false
  }
}

function selectQuestionPreview(question: Question) {
  questionPreview.value = question
}

function parseQuestionAnswer(answerJson?: string) {
  if (!answerJson) return null
  try {
    return JSON.parse(answerJson)
  } catch {
    return answerJson
  }
}

function formatQuestionAnswer(question?: Question | null) {
  if (!question) return '暂无参考答案'
  const parsed = parseQuestionAnswer(question.answerJson)
  if (Array.isArray(parsed)) {
    const values = parsed.map(item => String(item ?? '').trim()).filter(Boolean)
    return values.length > 0 ? values.join(question.type === 'MULTIPLE' ? '、' : ' / ') : '暂无参考答案'
  }
  if (parsed && typeof parsed === 'object') {
    return JSON.stringify(parsed, null, 2)
  }
  const text = String(parsed ?? '').trim()
  return text || '暂无参考答案'
}

function searchQuestions() {
  questionQuery.page = 1
  loadQuestions()
}

function handleSubjectChange() {
  questionQuery.chapter = ''
  searchQuestions()
}

async function handleQuestionBankChange() {
  questionQuery.subject = ''
  questionQuery.chapter = ''
  questionQuery.page = 1
  await Promise.all([loadCategories(), loadQuestions()])
}

function resetQuestionFilters() {
  questionQuery.keyword = ''
  questionQuery.subject = ''
  questionQuery.chapter = ''
  questionQuery.type = ''
  questionQuery.difficulty = ''
  questionQuery.bankType = ''
  handleQuestionBankChange()
}

function addQuestion(question: Question) {
  if (selectedIdSet.value.has(question.id)) return
  selectedQuestions.value.push({ ...question, assignedScore: Number(question.score || 1) })
}

function removeSelected(id: number) {
  selectedQuestions.value = selectedQuestions.value.filter(item => item.id !== id)
}

function closeAssignDialog() {
  assignVisible.value = false
}

function handleAssignClosed() {
  assigningExam.value = null
  questionPreview.value = null
}

async function clearSelected() {
  await ElMessageBox.confirm('确认清空已选试题？', '清空选题', { type: 'warning' })
  selectedQuestions.value = []
}

async function saveAssign() {
  if (!assigningExam.value) {
    ElMessage.warning('当前考试信息缺失，请关闭弹窗后重新打开选题')
    return
  }
  if (selectedQuestions.value.length === 0) {
    ElMessage.warning('请至少选择一道题目')
    return
  }
  const invalid = selectedQuestions.value.find(item => !item.id || !Number.isFinite(Number(item.assignedScore)) || Number(item.assignedScore) <= 0)
  if (invalid) {
    ElMessage.warning('已选试题中存在无效题目或无效分值，请检查后再保存')
    return
  }
  if (targetScore.value > 0 && selectedTotalScore.value !== targetScore.value) {
    ElMessage.warning(`当前已选总分为 ${selectedTotalScore.value}，保存后会按已选题目分值更新考试总分`)
  }
  const examId = assigningExam.value.id
  const payload = {
    questions: selectedQuestions.value.map((item, index) => ({
      questionId: item.id,
      score: Number(item.assignedScore || item.score || 1),
      sortOrder: index + 1
    }))
  }
  saving.value = true
  try {
    await assignExamQuestionsApi(examId, payload)
    ElMessage.success('考试题目已保存')
    assignVisible.value = false
  } catch (error) {
    const message = error instanceof Error ? error.message : '请查看后端日志或网络请求详情'
    ElMessage.error(`保存选题失败：${message}`)
    return
  } finally {
    saving.value = false
  }
  reloadAll().catch(() => {
    ElMessage.warning('组卷已保存，但考试列表刷新失败，请手动刷新页面')
  })
}

async function publish(row: Exam) {
  if (Number(row.questionCount || 0) === 0) {
    ElMessage.warning('请先为考试配置题目，再发布考试')
    return
  }
  await ElMessageBox.confirm(`确认发布「${row.name}」？发布后学生端将可以看到该考试。`, '发布考试', { type: 'warning' })
  await publishExamApi(row.id)
  ElMessage.success('考试已发布')
  await reloadAll()
}

onMounted(async () => {
  await Promise.all([loadCategories(), loadOverview(), load()])
})
</script>

<style scoped>
.exam-page {
  width: 100%;
  min-height: calc(100vh - 64px);
  overflow-x: hidden;
  background:
    radial-gradient(circle at 0% 0%, rgba(16, 185, 129, 0.12), transparent 30%),
    radial-gradient(circle at 100% 2%, rgba(37, 99, 235, 0.1), transparent 28%),
    #f1f5f9;
  padding: 20px 24px;
}

.exam-hero {
  display: flex;
  gap: 24px;
  align-items: stretch;
  justify-content: space-between;
  border: 1px solid rgba(226, 232, 240, 0.9);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.88);
  padding: 24px;
  box-shadow: 0 18px 42px rgba(15, 23, 42, 0.07);
  backdrop-filter: blur(18px);
}

.hero-actions {
  display: flex;
  flex-shrink: 0;
  align-items: flex-start;
  gap: 10px;
}

.exam-metric {
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  background: #fff;
  padding: 20px;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.05);
}

.metric-icon {
  display: flex;
  width: 44px;
  height: 44px;
  align-items: center;
  justify-content: center;
  border-radius: 8px;
}

.exam-search {
  width: 240px;
}

.exam-action-grid {
  display: grid;
  width: 100%;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}

.exam-action-grid :deep(.el-button) {
  width: 100%;
  margin-left: 0;
  justify-content: center;
}

.exam-table {
  width: 100%;
  overflow: hidden;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}

.time-dot {
  display: inline-block;
  width: 7px;
  height: 7px;
  flex: 0 0 auto;
  border-radius: 999px;
}

.mini-stat {
  border-radius: 8px;
  background: #f8fafc;
  padding: 8px 4px;
}

.mini-stat strong,
.mini-stat span {
  display: block;
}

.mini-stat strong {
  font-size: 15px;
  color: #0f172a;
}

.mini-stat span {
  margin-top: 2px;
  font-size: 11px;
  color: #64748b;
}

.check-row {
  display: grid;
  grid-template-columns: 22px minmax(0, 1fr);
  gap: 10px;
  align-items: flex-start;
  border-radius: 8px;
  background: #f8fafc;
  padding: 12px;
}

.recent-exam {
  display: grid;
  width: 100%;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 6px 10px;
  align-items: center;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  background: #fff;
  padding: 12px;
  text-align: left;
  transition: border-color 0.16s ease, box-shadow 0.16s ease;
}

.recent-exam:hover {
  border-color: #99f6e4;
  box-shadow: 0 8px 24px rgba(15, 118, 110, 0.08);
}

.form-section {
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  padding: 16px 16px 4px;
}

.form-section + .form-section {
  margin-top: 14px;
}

.form-section-title {
  margin-bottom: 14px;
  font-weight: 600;
  color: #0f172a;
}

.assign-summary {
  display: grid;
  gap: 12px;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  margin-bottom: 16px;
}

.summary-card {
  min-width: 0;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  background: #f8fafc;
  padding: 14px;
}

.summary-card span,
.summary-card strong {
  display: block;
}

.summary-card span {
  font-size: 13px;
  color: #64748b;
}

.summary-card strong {
  margin-top: 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: #0f172a;
}

.assign-body {
  display: grid;
  min-width: 0;
  gap: 16px;
  grid-template-columns: minmax(0, 1.25fr) 360px;
}

.question-pool,
.selected-panel {
  min-width: 0;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  background: #fff;
  padding: 16px;
}

.question-preview-card {
  margin-bottom: 14px;
  border: 1px solid #bfdbfe;
  border-radius: 8px;
  background:
    linear-gradient(135deg, rgba(239, 246, 255, 0.92), rgba(248, 250, 252, 0.98));
  padding: 16px;
}

.preview-score-box {
  display: flex;
  min-width: 88px;
  flex-direction: column;
  gap: 6px;
  border: 1px solid #dbeafe;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.88);
  padding: 12px 14px;
  text-align: right;
}

.preview-score-box span {
  font-size: 12px;
  color: #64748b;
}

.preview-score-box strong {
  font-size: 22px;
  color: #0f172a;
}

.preview-option {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  border: 1px solid #dbeafe;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.92);
  padding: 10px 12px;
  color: #334155;
}

.preview-option.is-correct {
  border-color: #86efac;
  background: #f0fdf4;
}

.preview-option-label {
  display: inline-flex;
  width: 28px;
  height: 28px;
  flex: 0 0 auto;
  align-items: center;
  justify-content: center;
  border-radius: 6px;
  background: #e2e8f0;
  color: #0f172a;
  font-weight: 700;
}

.preview-block {
  border: 1px solid #dbeafe;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.92);
  padding: 12px 14px;
}

.preview-block-title {
  margin-bottom: 8px;
  font-size: 13px;
  font-weight: 600;
  color: #0f172a;
}

.question-stem-button {
  display: block;
  width: 100%;
  overflow: hidden;
  color: #0f172a;
  text-align: left;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.question-stem-button:hover {
  color: #2563eb;
}

.filter-grid {
  display: grid;
  gap: 10px;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  margin-bottom: 14px;
}

.score-box {
  margin-bottom: 14px;
  border-radius: 8px;
  background: #f8fafc;
  padding: 14px;
}

.selected-empty {
  border: 1px dashed #cbd5e1;
  border-radius: 8px;
  background: #f8fafc;
  padding: 34px 16px;
  text-align: center;
  font-size: 14px;
  color: #64748b;
}

.selected-card {
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  background: #fff;
  padding: 12px;
}

.assign-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.in-dialog-action {
  position: sticky;
  bottom: 0;
  z-index: 3;
  margin: 16px -4px -4px;
  border-top: 1px solid #e2e8f0;
  background: rgba(255, 255, 255, 0.96);
  padding: 14px 4px 4px;
  backdrop-filter: blur(12px);
}

.line-clamp-2 {
  display: -webkit-box;
  overflow: hidden;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

:deep(.exam-pick-dialog) {
  max-width: 1560px;
}

@media (max-width: 1280px) {
  .assign-summary {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .assign-body {
    grid-template-columns: minmax(0, 1fr);
  }

  .filter-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 768px) {
  .exam-page {
    padding: 16px;
  }

  .exam-action-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .exam-hero,
  .hero-actions,
  .assign-footer {
    flex-direction: column;
  }

  .hero-actions,
  .exam-search {
    width: 100%;
  }

  .assign-summary,
  .filter-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
