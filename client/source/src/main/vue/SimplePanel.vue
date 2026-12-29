<script setup lang="ts">
import { ref } from 'vue'

interface Host {
  setFaEnabled(value: boolean): void
  setFaHud(value: boolean): void
  setFaSafety(value: boolean): void
  setFaVolume(value: Float): void
  setCalloutsEnabled(value: boolean): void
  setCalloutVolume(value: Float): void
  setCallout(threshold: number, value: boolean): void
  setAirbus(value: boolean): void
  openFaSettings(): void
  openModHub(): void
  openHardcore(): void
  close(): void
}

const props = defineProps<{
  initialFaReady: boolean
  initialFaEnabled: boolean
  initialFaHud: boolean
  initialFaSafety: boolean
  initialFaVolume: Float
  initialCalloutsEnabled: boolean
  initialCalloutVolume: Float
  initialCallout100: boolean
  initialCallout50: boolean
  initialCallout40: boolean
  initialCallout30: boolean
  initialCallout20: boolean
  initialCallout10: boolean
  initialCallout5: boolean
  initialAirbus: boolean
  modVersion: string
  initialTab: number
  host: Host
}>()

const tabLabels = ['飞行辅助', '高度呼号', '按键', '关于']
const tab = ref<number>(props.initialTab)
const faReady = ref<boolean>(props.initialFaReady)
const version = ref<string>(props.modVersion)
const faEnabled = ref<boolean>(props.initialFaEnabled)
const faHud = ref<boolean>(props.initialFaHud)
const faSafety = ref<boolean>(props.initialFaSafety)
const faVolume = ref<Float>(props.initialFaVolume)
const calloutsEnabled = ref<boolean>(props.initialCalloutsEnabled)
const calloutVolume = ref<Float>(props.initialCalloutVolume)
const callout100 = ref<boolean>(props.initialCallout100)
const callout50 = ref<boolean>(props.initialCallout50)
const callout40 = ref<boolean>(props.initialCallout40)
const callout30 = ref<boolean>(props.initialCallout30)
const callout20 = ref<boolean>(props.initialCallout20)
const callout10 = ref<boolean>(props.initialCallout10)
const callout5 = ref<boolean>(props.initialCallout5)
const airbus = ref<boolean>(props.initialAirbus)

function onFaEnabled(value: boolean) {
  faEnabled.value = value
  props.host.setFaEnabled(value)
}

function onFaHud(value: boolean) {
  faHud.value = value
  props.host.setFaHud(value)
}

function onFaSafety(value: boolean) {
  faSafety.value = value
  props.host.setFaSafety(value)
}

function onFaVolume(value: Float) {
  faVolume.value = value
  props.host.setFaVolume(value)
}

function onCalloutsEnabled(value: boolean) {
  calloutsEnabled.value = value
  props.host.setCalloutsEnabled(value)
}

function onCalloutVolume(value: Float) {
  calloutVolume.value = value
  props.host.setCalloutVolume(value)
}

function onCallout100(value: boolean) {
  callout100.value = value
  props.host.setCallout(100, value)
}

function onCallout50(value: boolean) {
  callout50.value = value
  props.host.setCallout(50, value)
}

function onCallout40(value: boolean) {
  callout40.value = value
  props.host.setCallout(40, value)
}

function onCallout30(value: boolean) {
  callout30.value = value
  props.host.setCallout(30, value)
}

function onCallout20(value: boolean) {
  callout20.value = value
  props.host.setCallout(20, value)
}

function onCallout10(value: boolean) {
  callout10.value = value
  props.host.setCallout(10, value)
}

function onCallout5(value: boolean) {
  callout5.value = value
  props.host.setCallout(5, value)
}

function onAirbus(value: boolean) {
  airbus.value = value
  props.host.setAirbus(value)
}

function openFaSettings() {
  props.host.openFaSettings()
}

function openModHub() {
  props.host.openModHub()
}

function openHardcore() {
  props.host.openHardcore()
}

function onClose() {
  props.host.close()
}
</script>

<template>
  <hub theme="modern">
    <div direction="row" class="header">
      <label role="heading" class="grow">Mcoo Flight Simulator</label>
      <div direction="row" class="actions">
        <button id="mod-hub" variant="ghost" @click="openModHub">模组中心</button>
        <button id="hardcore" variant="secondary" @click="openHardcore">硬核面板</button>
        <button id="done" variant="primary" @click="onClose">完成</button>
      </div>
    </div>

    <tabs id="main-tabs" :items="tabLabels" :selected="tab" @select="tab = $event" />

    <div v-if="tab === 0" direction="column" class="page" gap="xs">
      <div direction="row" class="row">
        <label class="grow">FA 总开关</label>
        <toggle id="fa-enabled" :value="faEnabled" :disabled="!faReady" @change="onFaEnabled" />
      </div>
      <div direction="row" class="row">
        <label class="grow">HUD</label>
        <toggle id="fa-hud" :value="faHud" :disabled="!faReady" @change="onFaHud" />
      </div>
      <div direction="row" class="row">
        <label class="grow">安全功能</label>
        <toggle id="fa-safety" :value="faSafety" :disabled="!faReady" @change="onFaSafety" />
      </div>
      <div direction="row" class="row">
        <label class="grow">告警音量</label>
        <slider id="fa-volume" :value="faVolume" :disabled="!faReady" @change="onFaVolume" />
      </div>
      <button id="fa-settings" class="wide" variant="secondary" :disabled="!faReady" @click="openFaSettings">打开 FlightAssistant 设置</button>
    </div>

    <div v-if="tab === 1" direction="column" class="page" gap="xs">
      <div direction="row" class="row">
        <label class="grow">高度呼号总开关</label>
        <toggle id="callouts-enabled" :value="calloutsEnabled" @change="onCalloutsEnabled" />
      </div>
      <div direction="row" class="row">
        <label class="grow">呼号音量</label>
        <slider id="callout-volume" :value="calloutVolume" @change="onCalloutVolume" />
      </div>
      <div direction="row" class="columns">
        <div direction="column" class="column" gap="xs">
          <div direction="row" class="row">
            <label class="grow">100</label>
            <toggle id="callout-100" :value="callout100" @change="onCallout100" />
          </div>
          <div direction="row" class="row">
            <label class="grow">50</label>
            <toggle id="callout-50" :value="callout50" @change="onCallout50" />
          </div>
          <div direction="row" class="row">
            <label class="grow">40</label>
            <toggle id="callout-40" :value="callout40" @change="onCallout40" />
          </div>
          <div direction="row" class="row">
            <label class="grow">30</label>
            <toggle id="callout-30" :value="callout30" @change="onCallout30" />
          </div>
        </div>
        <div direction="column" class="column" gap="xs">
          <div direction="row" class="row">
            <label class="grow">20</label>
            <toggle id="callout-20" :value="callout20" @change="onCallout20" />
          </div>
          <div direction="row" class="row">
            <label class="grow">10</label>
            <toggle id="callout-10" :value="callout10" @change="onCallout10" />
          </div>
          <div direction="row" class="row">
            <label class="grow">5</label>
            <toggle id="callout-5" :value="callout5" @change="onCallout5" />
          </div>
          <div direction="row" class="row">
            <label class="grow">AIRBUS 音效</label>
            <toggle id="airbus" :value="airbus" :disabled="!faReady" @change="onAirbus" />
          </div>
        </div>
      </div>
    </div>

    <div v-if="tab === 2" direction="column" class="page fill" gap="xs">
      <slot name="keybinds">
        <label>按键列表由宿主编排</label>
      </slot>
    </div>

    <div v-if="tab === 3" direction="column" class="page about" gap="xs">
      <div direction="row" class="headline">
        <label role="heading">MCOO FLIGHT SIMULATOR</label>
      </div>
      <label>v{{ version }}</label>
      <label>面向 Minecraft 26.2 / Fabric 的客户端飞行模拟整合模组。</label>
      <label>集成 Airbus 高度呼号与 FlightAssistant 飞行辅助，支持自动油门、自动驾驶、盲降、航图与导航数据。</label>
      <label>界面由 HiOre 2.0 的 Vue 3 AOT 与 Modern 主题驱动。</label>
      <label>本项目以 GPL-3.0-only 许可发布，不提供任何担保；内嵌 FlightAssistant 为 LGPL-3.0-only。</label>
      <label>感谢 FlightAssistant、HiOre 与 Mcoo 社区的测试与反馈。</label>
      <label>作者：RSDPolarbear &amp; McooServers · Copyright © McooServers</label>
    </div>
  </hub>
</template>

<style scoped>
.header {
  flex-direction: row;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-sm);
}
.actions {
  flex-direction: row;
  align-items: center;
  gap: var(--space-xs);
}
.grow {
  flex-grow: 1;
}
.page {
  flex-grow: 1;
}
.fill {
  flex-grow: 1;
  min-height: 0;
}
.row {
  flex-direction: row;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-sm);
}
.columns {
  flex-direction: row;
  align-items: flex-start;
  gap: var(--space-md);
}
.column {
  flex-grow: 1;
  flex-direction: column;
  gap: var(--space-xs);
}
.about {
  padding: var(--space-sm);
  gap: var(--space-xs);
}
.wide {
  width: var(--size-scene-extra-wide);
}
.headline {
  flex-direction: row;
  align-items: center;
}
</style>
