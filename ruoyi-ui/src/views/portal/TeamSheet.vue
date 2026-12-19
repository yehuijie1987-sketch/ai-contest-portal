<template>
  <div class="sheet">
    <strong>{{ form.teamName || '未命名队伍' }} · {{ form.members.length }} 人</strong>
    <p>{{ [form.college, form.track && '意向赛道 ' + form.track, form.intro].filter(Boolean).join(' · ') }}</p>
    <div v-for="(m,i) in form.members" :key="i" class="row">
      <b>{{ i === 0 ? '队长' : '队员 ' + i }}　{{ m.realName }}</b>
      <div>{{ [m.studentNo, m.college, m.className, m.phone, m.email].filter(Boolean).join(' · ') }}</div>
      <small v-if="m.userName">登录账号　{{ m.userName }}</small>
      <small v-else-if="!m.userId && i">新建学生账号</small>
    </div>
    <div v-for="(a,i) in form.advisors" :key="'a'+i" class="row">
      <b>指导教师　{{ a.name }}</b> {{ a.unit }} {{ a.phone }}
    </div>
  </div>
</template>
<script>
export default { props: { form: { type: Object, required: true } } }
</script>
<style scoped>
.sheet { overflow-wrap: anywhere; line-height: 1.7; font-size: 14px; color: #554840; }
.sheet strong { font-size: 18px; color: #29221e; }
.row { padding: 12px 0; border-top: 1px solid #eee5dc; }
.row small { color: #736861; }
</style>
