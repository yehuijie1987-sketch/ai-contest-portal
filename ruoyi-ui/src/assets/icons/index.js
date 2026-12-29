import Vue from 'vue'
import SvgIcon from '@/components/SvgIcon'
import sprite from './sprite'

Vue.component('svg-icon', SvgIcon)

if (!document.getElementById('contest-svg-sprite')) {
  const spriteDocument = new DOMParser().parseFromString(sprite, 'image/svg+xml')
  const root = spriteDocument.documentElement
  root.id = 'contest-svg-sprite'
  root.style.display = 'none'
  root.setAttribute('aria-hidden', 'true')
  document.body.appendChild(root)
}
