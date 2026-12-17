<template>
  <canvas ref="cv" class="dot-matrix" :style="{ width: '100%', height: 'auto', display: 'block' }"></canvas>
</template>

<script>
const PALETTE = ['#22D3EE', '#F472B6', '#FACC15', '#4ADE80', '#A78BFA', '#FB923C']
export default {
  name: 'DotMatrix',
  props: {
    text: { type: String, default: 'AI' },
    width: { type: Number, default: 680 },
    height: { type: Number, default: 340 }
  },
  data() { return { dots: [], raf: 0, t: 0 } },
  mounted() {
    const cv = this.$refs.cv
    cv.width = this.width; cv.height = this.height
    this.ctx = cv.getContext('2d')
    this.build()
    this.reduce = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches
    if (this.reduce) { this.draw(0) } else { this.loop() }
  },
  beforeDestroy() { cancelAnimationFrame(this.raf) },
  methods: {
    build() {
      const W = this.width, H = this.height
      const off = document.createElement('canvas'); off.width = W; off.height = H
      const c = off.getContext('2d')
      c.fillStyle = '#fff'
      c.textAlign = 'center'; c.textBaseline = 'middle'
      const fs = Math.min(H * 0.72, W / (this.text.length * 0.62))
      c.font = `900 ${fs}px "Noto Sans SC", "PingFang SC", sans-serif`
      c.fillText(this.text, W / 2, H / 2 + fs * 0.04)
      const data = c.getImageData(0, 0, W, H).data
      const gap = 7
      this.dots = []
      for (let y = 0; y < H; y += gap) {
        for (let x = 0; x < W; x += gap) {
          const a = data[(y * W + x) * 4 + 3]
          if (a > 128) {
            const ci = Math.floor((x * 0.7 + y * 1.3) / 46) % PALETTE.length
            this.dots.push({ x, y, c: PALETTE[(ci + PALETTE.length) % PALETTE.length], ph: Math.random() * Math.PI * 2, r: 2.1 + Math.random() * 0.8 })
          }
        }
      }
    },
    draw(t) {
      const ctx = this.ctx, W = this.width, H = this.height
      ctx.clearRect(0, 0, W, H)
      const wave = (t * 0.0006) % (Math.PI * 2)
      for (const d of this.dots) {
        const tw = 0.5 + 0.5 * Math.sin(t * 0.002 + d.ph)
        const wv = 0.6 + 0.4 * Math.sin(d.x * 0.012 + wave)
        const alpha = 0.35 + 0.65 * tw * wv
        ctx.globalAlpha = alpha
        ctx.fillStyle = d.c
        ctx.shadowColor = d.c
        ctx.shadowBlur = 8
        ctx.beginPath(); ctx.arc(d.x, d.y, d.r, 0, Math.PI * 2); ctx.fill()
      }
      ctx.globalAlpha = 1; ctx.shadowBlur = 0
    },
    loop() {
      this.t += 16
      this.draw(this.t)
      this.raf = requestAnimationFrame(this.loop)
    }
  }
}
</script>