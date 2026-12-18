<template>
  <div v-loading="busy" class="app-container planner">
    <div class="row head">
      <h2>评审方案管理</h2>
      <el-select v-if="lib.events" :value="eventKey(lib)" filterable @change="switchEvent">
        <el-option v-for="e in lib.events" :key="eventKey(e)" :value="eventKey(e)" :label="e.schoolCode+' · '+e.contestName" />
      </el-select>
      <el-button @click="addTrack">＋ 新增赛道</el-button>
    </div>
    <template v-if="p">
      <div class="row tabs">
        <el-button v-for="(v,k) in lib.plans" :key="k" :type="k===track?'primary':''" @click="choose(k)">{{ k }} · {{ v.trackName }}{{ v.enabled?'':'（已停用）' }}</el-button>
      </div>
      <p v-if="!lib.plans[track]">正在新建 {{ track }} 赛道，发布后参赛者即可选用。</p>
      <div class="columns">
        <main>
          <el-card shadow="never">
            <div class="row"><strong>{{ track }} 赛道 · {{ p.version ? '版本 '+p.version : '默认方案' }}</strong>
              <el-tag :type="locked?'warning':'success'">{{ locked?'已开评，方案锁定':'可编辑' }}</el-tag>
              <el-switch v-model="p.enabled" active-text="启用赛道" :disabled="locked" />
            </div>
            <div class="row">
              <el-select placeholder="选用模板或历史版本" :value="null" :disabled="locked" @change="apply">
                <el-option-group v-for="g in sources" :key="g.label" :label="g.label">
                  <el-option v-for="(v,i) in g.items" :key="i" :label="v.label || v.title" :value="g.label+'|'+i" />
                </el-option-group>
              </el-select>
              <el-button :disabled="locked" @click="p.dimensions=[];p.deductions=[];p.redlines=[]">清空评分表</el-button>
            </div>
            <div class="row"><label>赛道名称</label><el-input v-model.trim="p.trackName" :disabled="locked" maxlength="40" />
              <label>方案名称</label><el-input v-model.trim="p.title" :disabled="locked" maxlength="80" /></div>
          </el-card>
          <el-form :disabled="locked" size="small" label-position="top">
            <el-card shadow="never">
              <div class="row"><strong>评分维度</strong><span>拖动排序或使用箭头</span><el-button @click="p.dimensions.push({name:'',desc:'',max:10,ev:'work'})">＋ 添加维度</el-button></div>
              <div v-for="(d,i) in p.dimensions" :key="i" class="dim" :draggable="!locked" @dragstart="drag=i" @dragover.prevent @drop.prevent="move(drag,i)">
                <div class="row"><b>{{ i+1 }}</b><el-input v-model.trim="d.name" placeholder="维度名称" maxlength="60" />
                  <el-input-number v-model="d.max" :min="1" :max="100" :precision="0" controls-position="right" />
                  <el-select v-model="d.ev"><el-option label="看作品" value="work" /><el-option label="看材料" value="material" /><el-option label="声明核验" value="declare" /></el-select>
                  <el-button icon="el-icon-top" :disabled="!i" @click="move(i,i-1)" /><el-button icon="el-icon-bottom" :disabled="i===p.dimensions.length-1" @click="move(i,i+1)" />
                  <el-button icon="el-icon-delete" @click="p.dimensions.splice(i,1)" />
                </div>
                <el-input v-model="d.desc" placeholder="给专家的评分说明" maxlength="500" />
              </div>
              <h4>评分档次 · 各档起点占单项满分的百分比</h4>
              <div class="row" v-for="(label,i) in p.bandLabels" :key="'b'+i"><el-input v-model="p.bandLabels[i]" /><el-input-number v-if="i<3" v-model="p.thresholds[i]" :min="1" :max="100" /><span v-else>0</span>%</div>
              <h4>扣分项</h4>
              <div class="row" v-for="(d,i) in p.deductions" :key="'d'+i"><el-input v-model="d.label" /><el-input-number v-model="d.points" :min="1" :max="100" /><el-button icon="el-icon-delete" @click="p.deductions.splice(i,1)" /></div>
              <el-button @click="p.deductions.push({label:'',points:1})">＋ 扣分项</el-button>
              <h4>否决项 · 管理员复核</h4>
              <div class="row" v-for="(r,i) in p.redlines" :key="'r'+i"><el-input v-model="p.redlines[i]" /><el-button icon="el-icon-delete" @click="p.redlines.splice(i,1)" /></div>
              <el-button @click="p.redlines.push('')">＋ 否决项</el-button>
            </el-card>
            <el-card shadow="never">
              <strong>评审与计分规则</strong>
              <div class="row"><el-checkbox v-model="p.blind">盲评</el-checkbox><el-checkbox v-model="p.avoid">指导教师回避</el-checkbox><el-checkbox v-model="p.manual">仅手动分配</el-checkbox><el-checkbox v-model="p.requireComment">评语必填</el-checkbox></div>
              <div class="grid">
                <el-form-item v-for="f in fields" :key="f[0]" :label="f[1]"><el-input-number v-model="p[f[0]]" :min="f[2]" :max="f[3]" :precision="0" /></el-form-item>
                <el-form-item label="计分方式"><el-select v-model="p.method"><el-option label="算术平均" value="average" /><el-option label="去一高一低（至少5份）" value="trim" /><el-option label="按专家类别加权" value="weighted" /></el-select></el-form-item>
                <el-form-item label="材料缺失"><el-select v-model="p.missing"><el-option label="该项零分" value="zero" /><el-option label="按其余项折算百分制" value="scale" /><el-option label="退回补充，暂不计分" value="return" /></el-select></el-form-item>
                <template v-if="p.method==='weighted'">
                  <el-form-item label="校内及其他专家权重"><el-input-number v-model="p.internalWeight" :min="1" :max="100" /></el-form-item>
                  <el-form-item label="校外专家权重"><el-input-number v-model="p.externalWeight" :min="1" :max="100" /></el-form-item>
                </template>
              </div>
              <p>专家 {{ 100-p.votePercent }}% ＋ 大众投票 {{ p.votePercent }}%。票数按有效票数除以满分票数折算，最高 100 分。</p>
            </el-card>
          </el-form>
        </main>
        <aside>
          <el-card shadow="never">
            <div class="row"><strong>评分表预览</strong><b :class="{bad:sum!==100}">{{ sum }} / 100 分</b></div>
            <div class="row">
              <el-button type="primary" :disabled="locked || sum!==100 || busy" @click="save(false)">发布方案</el-button>
              <el-button @click="save(true)">另存模板</el-button>
            </div>
            <div v-for="(d,i) in p.dimensions" :key="i" class="preview">
              <b>{{ d.name || '未命名' }} · {{ d.max }} 分</b>
              <el-progress :percentage="d.max || 0" :show-text="false" color="#dd520d" />
              <p>{{ d.desc }}</p>
            </div>
            <p>{{ p.blind?'盲评':'实名评审' }} · 至少 {{ p.minimum }} 份有效评分</p>
            <p>发布只影响当前赛事和赛道。首份评分提交后锁定，可另存为本校模板。</p>
          </el-card>
        </aside>
      </div>
    </template>
  </div>
</template>
<script>
import request from '@/utils/request'
const url = '/contest/review/plan'
const copy = v => JSON.parse(JSON.stringify(v))
export default {
  name: 'ReviewPlan',
  data() {
    return { lib: {}, p: null, track: 'A', busy: false, drag: null, fields: [
      ['reviewers','每组至少几位专家',1,50], ['minimum','定稿最低有效评分数',1,50], ['spread','分差复核阈值',1,100],
      ['precision','单项小数位',0,2], ['votePercent','大众投票占比（%）',0,100], ['voteCap','满分票数',1,100000000]
    ] }
  },
  computed: {
    locked() { return this.lib.locked.includes(this.track) },
    sum() { return this.p.dimensions.reduce((s,d) => s + (d.max || 0),0) },
    sources() { return [{ label:'平台推荐',items:this.lib.presets }, { label:'本校模板',items:this.lib.templates },
      { label:'本场历史版本', items:this.lib.history.map(h=>({ ...h.plan, label:h.track+' · V'+h.version+' · '+h.plan.title+' · '+h.date })) }] }
  },
  created() { this.load() },
  methods: {
    eventKey(e) { return new URLSearchParams({ schoolCode:e.schoolCode,contestCode:e.contestCode }).toString() },
    switchEvent(key) { location.assign(location.pathname+'?'+key) },
    async load() {
      this.lib=(await request({ url })).data
      this.choose(this.track)
    },
    choose(k) { this.track=k; this.p=copy(this.lib.plans[k]) },
    apply(value) {
      const [group,i]=value.split('|')
      const v=this.sources.find(g=>g.label===group).items[i]
      this.p={ ...copy(v), version:this.p.version, trackName:this.p.trackName, enabled:this.p.enabled }
      delete this.p.label
    },
    addTrack() {
      const k='ABCDEFGHIJKLMNOPQRSTUVWXYZ'.split('').find(k=>!this.lib.plans[k])
      if (!k) return this.$message.warning('赛道编码已用完')
      this.track=k
      this.p={...copy(this.lib.presets[4]),trackName:k+' 赛道'}
    },
    move(from,to) { if (!this.locked && from!=null) this.p.dimensions.splice(to,0,this.p.dimensions.splice(from,1)[0]); this.drag=null },
    async save(template) {
      const data=copy(this.p)
      if (template) {
        const answer=await this.$prompt('模板名称','另存为本校模板',{inputValue:data.title}).catch(()=>null)
        if (!answer) return
        data.title=answer.value
      } else if (!await this.$confirm('确定发布 '+this.track+' 赛道的评分方案？','发布确认').catch(()=>false)) return
      this.busy=true
      try {
        await request({url:url+'/'+(template?'template':this.track),method:template?'post':'put',data})
        this.$message.success(template?'已保存为本校模板':'方案已发布')
        if (template) this.lib.templates.unshift(data)
        else await this.load()
      } finally { this.busy=false }
    }
  }
}
</script>
<style scoped>
.planner { color:#30231c; max-width:1500px; margin:auto }
.columns { display:grid; grid-template-columns:minmax(0,1fr) 310px; gap:20px }
.row { display:flex; gap:10px; align-items:center; flex-wrap:wrap; margin:12px 0 }
.row .el-button { margin:0 }
.head h2,.row strong { margin-right:auto }
.row > .el-input { flex:1; min-width:110px }
.dim { border-top:1px solid #eee2d7; padding:4px 0 16px }
.dim .el-input-number,.dim .el-select { width:110px }
.el-card { margin-bottom:18px }
.grid { display:grid; grid-template-columns:repeat(auto-fit,minmax(190px,1fr));gap:4px 14px }
.planner aside { padding:0; background:transparent; position:sticky;top:92px;align-self:start;max-height:calc(100vh - 110px);overflow:auto }
.preview { margin-top:18px;overflow-wrap:anywhere }
.el-progress { margin:7px 0 }
p,.row span { color:#786557;font-size:13px;line-height:1.6 }
b { color:#b84308 }
.bad { color:#b32020 }
@media(max-width:1020px){ .columns{display:block} aside{position:static;max-height:none} }
</style>
