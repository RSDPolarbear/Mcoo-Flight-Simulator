<script setup lang="ts">
import { ref } from 'vue'

// The hidden v-if="tab === 99" labels in the template are a workaround for the HiOre 26.74.100+26.2
// AOT compiler: a conditional <div> nested in a conditional group needs a conditional control
// child so its lastVis field is generated. The condition is unreachable and never renders.

interface Host {
  setFaEnabled(value: boolean): void
  setFaHud(value: boolean): void
  setFaSafety(value: boolean): void
  setFaVolume(value: Float): void
  setBoolean(key: string, value: boolean): void
  setInt(key: string, value: number): void
  setCalloutsEnabled(value: boolean): void
  setCalloutVolume(value: Float): void
  setCallout(threshold: number, value: boolean): void
  setAirbus(value: boolean): void
  setTab(tab: number): void
  openModHub(): void
  openHardcore(): void
  openSwitcher(): void
  close(): void
}

interface Settings {
  automationsAllowedInOverlays: boolean
  considerInvulnerability: boolean
  elytraDurabilityAlertMode: number
  elytraAutoOpen: boolean
  stallAlertMode: number
  stallAlertMethod: number
  stallLimitPitch: boolean
  stallAutoThrust: boolean
  voidAlertMode: number
  voidLimitPitch: boolean
  voidAutoThrust: boolean
  voidAutoPitch: boolean
  sinkRateAlertMode: number
  sinkRateAlertMethod: number
  sinkRateLimitPitch: boolean
  sinkRateAutoThrust: boolean
  sinkRateAutoPitch: boolean
  obstacleAlertMode: number
  obstacleAlertMethod: number
  obstacleLimitPitch: boolean
  obstacleAutoThrust: boolean
  obstacleAutoPitch: boolean
  altitudeLossAlert: boolean
  altitudeLossAlertMethod: number
  belowGlideSlopeAlertMode: number
  belowGlideSlopeAlertMethod: number
  fireworkExplosiveAlert: boolean
  fireworkLockExplosive: boolean
  fireworkLockObstacles: boolean
}

const props = defineProps<{
  initialFaReady: boolean
  initialFaEnabled: boolean
  initialFaHud: boolean
  initialFaSafety: boolean
  initialFaVolume: Float
  initialFa: Settings
  initialFaTab: number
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

const tab = ref<number>(props.initialTab)
const faTab = ref<number>(props.initialFaTab)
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

const automationsAllowed = ref<boolean>(props.initialFa.automationsAllowedInOverlays)
const considerInvulnerability = ref<boolean>(props.initialFa.considerInvulnerability)
const elytraDurabilityAlertMode = ref<number>(props.initialFa.elytraDurabilityAlertMode)
const elytraAutoOpen = ref<boolean>(props.initialFa.elytraAutoOpen)
const stallAlertMode = ref<number>(props.initialFa.stallAlertMode)
const stallAlertMethod = ref<number>(props.initialFa.stallAlertMethod)
const stallLimitPitch = ref<boolean>(props.initialFa.stallLimitPitch)
const stallAutoThrust = ref<boolean>(props.initialFa.stallAutoThrust)
const voidAlertMode = ref<number>(props.initialFa.voidAlertMode)
const voidLimitPitch = ref<boolean>(props.initialFa.voidLimitPitch)
const voidAutoThrust = ref<boolean>(props.initialFa.voidAutoThrust)
const voidAutoPitch = ref<boolean>(props.initialFa.voidAutoPitch)
const sinkRateAlertMode = ref<number>(props.initialFa.sinkRateAlertMode)
const sinkRateAlertMethod = ref<number>(props.initialFa.sinkRateAlertMethod)
const sinkRateLimitPitch = ref<boolean>(props.initialFa.sinkRateLimitPitch)
const sinkRateAutoThrust = ref<boolean>(props.initialFa.sinkRateAutoThrust)
const sinkRateAutoPitch = ref<boolean>(props.initialFa.sinkRateAutoPitch)
const obstacleAlertMode = ref<number>(props.initialFa.obstacleAlertMode)
const obstacleAlertMethod = ref<number>(props.initialFa.obstacleAlertMethod)
const obstacleLimitPitch = ref<boolean>(props.initialFa.obstacleLimitPitch)
const obstacleAutoThrust = ref<boolean>(props.initialFa.obstacleAutoThrust)
const obstacleAutoPitch = ref<boolean>(props.initialFa.obstacleAutoPitch)
const altitudeLossAlert = ref<boolean>(props.initialFa.altitudeLossAlert)
const altitudeLossAlertMethod = ref<number>(props.initialFa.altitudeLossAlertMethod)
const belowGlideSlopeAlertMode = ref<number>(props.initialFa.belowGlideSlopeAlertMode)
const belowGlideSlopeAlertMethod = ref<number>(props.initialFa.belowGlideSlopeAlertMethod)
const fireworkExplosiveAlert = ref<boolean>(props.initialFa.fireworkExplosiveAlert)
const fireworkLockExplosive = ref<boolean>(props.initialFa.fireworkLockExplosive)
const fireworkLockObstacles = ref<boolean>(props.initialFa.fireworkLockObstacles)

const alertModeLabels = ['警告 + 注意', '警告', '注意', '关闭']
const alertMethodLabels = ['屏幕 + 声音', '仅声音', '仅屏幕']
const faTabLabels = ['通用', '失速', '虚空', '下沉', '障碍', '下滑', '烟花']

function selectMain0() { tab.value = 0; props.host.setTab(0) }
function selectMain1() { tab.value = 1; props.host.setTab(1) }
function selectMain2() { tab.value = 2; props.host.setTab(2) }
function selectMain3() { tab.value = 3; props.host.setTab(3) }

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

function onAutomationsAllowed(value: boolean) {
  automationsAllowed.value = value
  props.host.setBoolean('automationsAllowedInOverlays', value)
}

function onConsiderInvulnerability(value: boolean) {
  considerInvulnerability.value = value
  props.host.setBoolean('considerInvulnerability', value)
}

function onElytraMode(value: number) {
  elytraDurabilityAlertMode.value = value
  props.host.setInt('elytraDurabilityAlertMode', value)
}

function onElytraAutoOpen(value: boolean) {
  elytraAutoOpen.value = value
  props.host.setBoolean('elytraAutoOpen', value)
}

function onStallAlertMode(value: number) {
  stallAlertMode.value = value
  props.host.setInt('stallAlertMode', value)
}

function onStallAlertMethod(value: number) {
  stallAlertMethod.value = value
  props.host.setInt('stallAlertMethod', value)
}

function onStallLimitPitch(value: boolean) {
  stallLimitPitch.value = value
  props.host.setBoolean('stallLimitPitch', value)
}

function onStallAutoThrust(value: boolean) {
  stallAutoThrust.value = value
  props.host.setBoolean('stallAutoThrust', value)
}

function onVoidAlertMode(value: number) {
  voidAlertMode.value = value
  props.host.setInt('voidAlertMode', value)
}

function onVoidLimitPitch(value: boolean) {
  voidLimitPitch.value = value
  props.host.setBoolean('voidLimitPitch', value)
}

function onVoidAutoThrust(value: boolean) {
  voidAutoThrust.value = value
  props.host.setBoolean('voidAutoThrust', value)
}

function onVoidAutoPitch(value: boolean) {
  voidAutoPitch.value = value
  props.host.setBoolean('voidAutoPitch', value)
}

function onSinkRateAlertMode(value: number) {
  sinkRateAlertMode.value = value
  props.host.setInt('sinkRateAlertMode', value)
}

function onSinkRateAlertMethod(value: number) {
  sinkRateAlertMethod.value = value
  props.host.setInt('sinkRateAlertMethod', value)
}

function onSinkRateLimitPitch(value: boolean) {
  sinkRateLimitPitch.value = value
  props.host.setBoolean('sinkRateLimitPitch', value)
}

function onSinkRateAutoThrust(value: boolean) {
  sinkRateAutoThrust.value = value
  props.host.setBoolean('sinkRateAutoThrust', value)
}

function onSinkRateAutoPitch(value: boolean) {
  sinkRateAutoPitch.value = value
  props.host.setBoolean('sinkRateAutoPitch', value)
}

function onObstacleAlertMode(value: number) {
  obstacleAlertMode.value = value
  props.host.setInt('obstacleAlertMode', value)
}

function onObstacleAlertMethod(value: number) {
  obstacleAlertMethod.value = value
  props.host.setInt('obstacleAlertMethod', value)
}

function onObstacleLimitPitch(value: boolean) {
  obstacleLimitPitch.value = value
  props.host.setBoolean('obstacleLimitPitch', value)
}

function onObstacleAutoThrust(value: boolean) {
  obstacleAutoThrust.value = value
  props.host.setBoolean('obstacleAutoThrust', value)
}

function onObstacleAutoPitch(value: boolean) {
  obstacleAutoPitch.value = value
  props.host.setBoolean('obstacleAutoPitch', value)
}

function onAltitudeLossAlert(value: boolean) {
  altitudeLossAlert.value = value
  props.host.setBoolean('altitudeLossAlert', value)
}

function onAltitudeLossAlertMethod(value: number) {
  altitudeLossAlertMethod.value = value
  props.host.setInt('altitudeLossAlertMethod', value)
}

function onBelowGlideSlopeAlertMode(value: number) {
  belowGlideSlopeAlertMode.value = value
  props.host.setInt('belowGlideSlopeAlertMode', value)
}

function onBelowGlideSlopeAlertMethod(value: number) {
  belowGlideSlopeAlertMethod.value = value
  props.host.setInt('belowGlideSlopeAlertMethod', value)
}

function onFireworkExplosiveAlert(value: boolean) {
  fireworkExplosiveAlert.value = value
  props.host.setBoolean('fireworkExplosiveAlert', value)
}

function onFireworkLockExplosive(value: boolean) {
  fireworkLockExplosive.value = value
  props.host.setBoolean('fireworkLockExplosive', value)
}

function onFireworkLockObstacles(value: boolean) {
  fireworkLockObstacles.value = value
  props.host.setBoolean('fireworkLockObstacles', value)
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

function openModHub() {
  props.host.openModHub()
}

function openHardcore() {
  props.host.openHardcore()
}

function openSwitcher() {
  props.host.openSwitcher()
}

function onClose() {
  props.host.close()
}
</script>

<template>
  <hub theme="soft">
    <div direction="row" class="shell">
      <surface id="nav-rail" variant="card" direction="column" class="sidebar" gap="sm" padding="sm">
        <div direction="column" class="rail-block" gap="xxs">
          <label role="heading">Mcoo</label>
          <slot name="brand">
            <label>FLIGHT SIMULATOR v{{ version }}</label>
          </slot>
        </div>
        <label class="rail-block">设置</label>
        <div direction="column" class="nav rail-block" gap="xs">
          <button v-if="tab === 0" id="main-tab-fa-active" variant="secondary" class="nav-item" @click="selectMain0">飞行辅助</button>
          <button v-if="tab !== 0" id="main-tab-fa" variant="ghost" class="nav-item" @click="selectMain0">飞行辅助</button>
          <button v-if="tab === 1" id="main-tab-callouts-active" variant="secondary" class="nav-item" @click="selectMain1">高度呼号</button>
          <button v-if="tab !== 1" id="main-tab-callouts" variant="ghost" class="nav-item" @click="selectMain1">高度呼号</button>
          <button v-if="tab === 2" id="main-tab-keybinds-active" variant="secondary" class="nav-item" @click="selectMain2">按键</button>
          <button v-if="tab !== 2" id="main-tab-keybinds" variant="ghost" class="nav-item" @click="selectMain2">按键</button>
          <button v-if="tab === 3" id="main-tab-about-active" variant="secondary" class="nav-item" @click="selectMain3">关于</button>
          <button v-if="tab !== 3" id="main-tab-about" variant="ghost" class="nav-item" @click="selectMain3">关于</button>
        </div>
        <div direction="column" class="rail-block" gap="xs">
          <button id="mod-switcher" variant="ghost" class="nav-item" @click="openSwitcher">切换模组</button>
          <button id="mod-hub" variant="ghost" class="nav-item" @click="openModHub">模组中心</button>
        </div>
      </surface>

      <div direction="column" class="main">
        <div direction="row" class="page-head">
          <div v-if="tab === 0" direction="column" class="page-titles">
            <label v-if="tab === 99"> </label>
            <label role="title">飞行辅助</label>
            <label>管理 HUD、告警与飞行保护策略。</label>
          </div>
          <div v-if="tab === 1" direction="column" class="page-titles">
            <label v-if="tab === 99"> </label>
            <label role="title">高度呼号</label>
            <label>设置 Airbus 高度呼号、音量与音效。</label>
          </div>
          <div v-if="tab === 2" direction="column" class="page-titles">
            <label v-if="tab === 99"> </label>
            <label role="title">按键</label>
            <label>管理本模组与飞行辅助的快捷键。</label>
          </div>
          <div v-if="tab === 3" direction="column" class="page-titles">
            <label v-if="tab === 99"> </label>
            <label role="title">关于</label>
            <label>版本、许可与致谢。</label>
          </div>
          <button id="hardcore" variant="secondary" class="hardcore" @click="openHardcore">硬核面板</button>
        </div>

        <tabs v-if="tab === 0" id="fa-tabs" class="fa-tabs" :items="faTabLabels" :selected="faTab" @select="faTab = $event" />

    <div v-if="tab === 0 && faTab === 0" direction="row" class="cards" gap="sm">
      <label v-if="tab === 99"> </label>
        <surface id="fa-main-card" variant="toolbar" direction="column" class="card" gap="xs" padding="xs">
          <label role="heading">总控与显示</label>
          <div direction="column" class="rows" gap="sm">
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
              <slider id="fa-volume" class="slider" :value="faVolume" :disabled="!faReady" @change="onFaVolume" />
            </div>
          </div>
        </surface>
        <surface id="fa-general-card" variant="toolbar" direction="column" class="card" gap="xs" padding="xs">
          <label role="heading">鞘翅与兼容</label>
          <div direction="column" class="rows" gap="sm">
            <div direction="row" class="row">
              <label class="grow">允许 GUI 自动化</label>
              <toggle id="automations-allowed" :value="automationsAllowed" :disabled="!faReady" @change="onAutomationsAllowed" />
            </div>
            <div direction="row" class="row">
              <label class="grow">考虑无敌状态</label>
              <toggle id="consider-invulnerability" :value="considerInvulnerability" :disabled="!faReady" @change="onConsiderInvulnerability" />
            </div>
            <div direction="row" class="row">
              <label class="grow">鞘翅耐久警报</label>
              <dropdown id="elytra-mode" class="control" :items="alertModeLabels" :selected="elytraDurabilityAlertMode" :disabled="!faReady" @select="onElytraMode" />
            </div>
            <div direction="row" class="row">
              <label class="grow">自动打开鞘翅</label>
              <toggle id="elytra-auto-open" :value="elytraAutoOpen" :disabled="!faReady" @change="onElytraAutoOpen" />
            </div>
          </div>
        </surface>
      </div>

    <div v-if="tab === 0 && faTab === 1" direction="row" class="cards" gap="sm">
      <label v-if="tab === 99"> </label>
        <surface id="fa-stall-card" variant="toolbar" direction="column" class="card" gap="xs" padding="xs">
          <label role="heading">警报设置</label>
          <div direction="column" class="rows" gap="sm">
            <div direction="row" class="row">
              <label class="grow">失速警报</label>
              <dropdown id="stall-mode" class="control" :items="alertModeLabels" :selected="stallAlertMode" :disabled="!faReady" @select="onStallAlertMode" />
            </div>
            <div direction="row" class="row">
              <label class="grow">警报方式</label>
              <dropdown id="stall-method" class="control" :items="alertMethodLabels" :selected="stallAlertMethod" :disabled="!faReady" @select="onStallAlertMethod" />
            </div>
          </div>
        </surface>
        <surface id="fa-stall-protection-card" variant="toolbar" direction="column" class="card" gap="xs" padding="xs">
          <label role="heading">飞行保护</label>
          <div direction="column" class="rows" gap="sm">
            <div direction="row" class="row">
              <label class="grow">限制俯仰</label>
              <toggle id="stall-limit-pitch" :value="stallLimitPitch" :disabled="!faReady" @change="onStallLimitPitch" />
            </div>
            <div direction="row" class="row">
              <label class="grow">自动推力</label>
              <toggle id="stall-auto-thrust" :value="stallAutoThrust" :disabled="!faReady" @change="onStallAutoThrust" />
            </div>
          </div>
        </surface>
      </div>

    <div v-if="tab === 0 && faTab === 2" direction="row" class="cards" gap="sm">
      <label v-if="tab === 99"> </label>
        <surface id="fa-void-card" variant="toolbar" direction="column" class="card" gap="xs" padding="xs">
          <label role="heading">警报设置</label>
          <div direction="column" class="rows" gap="sm">
            <div direction="row" class="row">
              <label class="grow">虚空警报</label>
              <dropdown id="void-mode" class="control" :items="alertModeLabels" :selected="voidAlertMode" :disabled="!faReady" @select="onVoidAlertMode" />
            </div>
            <div direction="row" class="row">
              <label class="grow">限制俯仰</label>
              <toggle id="void-limit-pitch" :value="voidLimitPitch" :disabled="!faReady" @change="onVoidLimitPitch" />
            </div>
          </div>
        </surface>
        <surface id="fa-void-protection-card" variant="toolbar" direction="column" class="card" gap="xs" padding="xs">
          <label role="heading">飞行保护</label>
          <div direction="column" class="rows" gap="sm">
            <div direction="row" class="row">
              <label class="grow">自动推力</label>
              <toggle id="void-auto-thrust" :value="voidAutoThrust" :disabled="!faReady" @change="onVoidAutoThrust" />
            </div>
            <div direction="row" class="row">
              <label class="grow">自动俯仰</label>
              <toggle id="void-auto-pitch" :value="voidAutoPitch" :disabled="!faReady" @change="onVoidAutoPitch" />
            </div>
          </div>
        </surface>
      </div>

    <div v-if="tab === 0 && faTab === 3" direction="row" class="cards" gap="sm">
      <label v-if="tab === 99"> </label>
        <surface id="fa-sink-card" variant="toolbar" direction="column" class="card" gap="xs" padding="xs">
          <label role="heading">警报设置</label>
          <div direction="column" class="rows" gap="sm">
            <div direction="row" class="row">
              <label class="grow">下沉率警报</label>
              <dropdown id="sink-mode" class="control" :items="alertModeLabels" :selected="sinkRateAlertMode" :disabled="!faReady" @select="onSinkRateAlertMode" />
            </div>
            <div direction="row" class="row">
              <label class="grow">警报方式</label>
              <dropdown id="sink-method" class="control" :items="alertMethodLabels" :selected="sinkRateAlertMethod" :disabled="!faReady" @select="onSinkRateAlertMethod" />
            </div>
          </div>
        </surface>
        <surface id="fa-sink-protection-card" variant="toolbar" direction="column" class="card" gap="xs" padding="xs">
          <label role="heading">飞行保护</label>
          <div direction="column" class="rows" gap="xs">
            <div direction="row" class="row">
              <label class="grow">限制俯仰</label>
              <toggle id="sink-limit-pitch" :value="sinkRateLimitPitch" :disabled="!faReady" @change="onSinkRateLimitPitch" />
            </div>
            <div direction="row" class="row">
              <label class="grow">自动推力</label>
              <toggle id="sink-auto-thrust" :value="sinkRateAutoThrust" :disabled="!faReady" @change="onSinkRateAutoThrust" />
            </div>
            <div direction="row" class="row">
              <label class="grow">自动俯仰</label>
              <toggle id="sink-auto-pitch" :value="sinkRateAutoPitch" :disabled="!faReady" @change="onSinkRateAutoPitch" />
            </div>
          </div>
        </surface>
      </div>

    <div v-if="tab === 0 && faTab === 4" direction="row" class="cards" gap="sm">
      <label v-if="tab === 99"> </label>
        <surface id="fa-obstacle-card" variant="toolbar" direction="column" class="card" gap="xs" padding="xs">
          <label role="heading">警报设置</label>
          <div direction="column" class="rows" gap="sm">
            <div direction="row" class="row">
              <label class="grow">障碍物警报</label>
              <dropdown id="obstacle-mode" class="control" :items="alertModeLabels" :selected="obstacleAlertMode" :disabled="!faReady" @select="onObstacleAlertMode" />
            </div>
            <div direction="row" class="row">
              <label class="grow">警报方式</label>
              <dropdown id="obstacle-method" class="control" :items="alertMethodLabels" :selected="obstacleAlertMethod" :disabled="!faReady" @select="onObstacleAlertMethod" />
            </div>
          </div>
        </surface>
        <surface id="fa-obstacle-protection-card" variant="toolbar" direction="column" class="card" gap="xs" padding="xs">
          <label role="heading">飞行保护</label>
          <div direction="column" class="rows" gap="xs">
            <div direction="row" class="row">
              <label class="grow">限制俯仰</label>
              <toggle id="obstacle-limit-pitch" :value="obstacleLimitPitch" :disabled="!faReady" @change="onObstacleLimitPitch" />
            </div>
            <div direction="row" class="row">
              <label class="grow">自动推力</label>
              <toggle id="obstacle-auto-thrust" :value="obstacleAutoThrust" :disabled="!faReady" @change="onObstacleAutoThrust" />
            </div>
            <div direction="row" class="row">
              <label class="grow">自动俯仰</label>
              <toggle id="obstacle-auto-pitch" :value="obstacleAutoPitch" :disabled="!faReady" @change="onObstacleAutoPitch" />
            </div>
          </div>
        </surface>
      </div>

    <div v-if="tab === 0 && faTab === 5" direction="row" class="cards" gap="sm">
      <label v-if="tab === 99"> </label>
        <surface id="fa-altitude-loss-card" variant="toolbar" direction="column" class="card" gap="xs" padding="xs">
          <label role="heading">高度损失</label>
          <div direction="column" class="rows" gap="sm">
            <div direction="row" class="row">
              <label class="grow">高度损失警报</label>
              <toggle id="altitude-loss-alert" :value="altitudeLossAlert" :disabled="!faReady" @change="onAltitudeLossAlert" />
            </div>
            <div direction="row" class="row">
              <label class="grow">警报方式</label>
              <dropdown id="altitude-loss-method" class="control" :items="alertMethodLabels" :selected="altitudeLossAlertMethod" :disabled="!faReady" @select="onAltitudeLossAlertMethod" />
            </div>
          </div>
        </surface>
        <surface id="fa-glide-card" variant="toolbar" direction="column" class="card" gap="xs" padding="xs">
          <label role="heading">下滑道</label>
          <div direction="column" class="rows" gap="sm">
            <div direction="row" class="row">
              <label class="grow">下滑道警报</label>
              <dropdown id="glide-mode" class="control" :items="alertModeLabels" :selected="belowGlideSlopeAlertMode" :disabled="!faReady" @select="onBelowGlideSlopeAlertMode" />
            </div>
            <div direction="row" class="row">
              <label class="grow">警报方式</label>
              <dropdown id="glide-method" class="control" :items="alertMethodLabels" :selected="belowGlideSlopeAlertMethod" :disabled="!faReady" @select="onBelowGlideSlopeAlertMethod" />
            </div>
          </div>
        </surface>
      </div>

    <div v-if="tab === 0 && faTab === 6" direction="row" class="cards" gap="sm">
      <label v-if="tab === 99"> </label>
        <surface id="fa-firework-card" variant="toolbar" direction="column" class="card" gap="xs" padding="xs">
          <label role="heading">烟花警报</label>
          <div direction="column" class="rows" gap="sm">
            <div direction="row" class="row">
              <label class="grow">爆炸警报</label>
              <toggle id="firework-explosive" :value="fireworkExplosiveAlert" :disabled="!faReady" @change="onFireworkExplosiveAlert" />
            </div>
            <div direction="row" class="row">
              <label class="grow">锁定爆炸</label>
              <toggle id="firework-lock-explosive" :value="fireworkLockExplosive" :disabled="!faReady" @change="onFireworkLockExplosive" />
            </div>
          </div>
        </surface>
        <surface id="fa-firework-lock-card" variant="toolbar" direction="column" class="card" gap="xs" padding="xs">
          <label role="heading">障碍物锁定</label>
          <div direction="column" class="rows" gap="sm">
            <div direction="row" class="row">
              <label class="grow">锁定障碍物</label>
              <toggle id="firework-lock-obstacles" :value="fireworkLockObstacles" :disabled="!faReady" @change="onFireworkLockObstacles" />
            </div>
          </div>
        </surface>
      </div>

    <div v-if="tab === 1" direction="row" class="cards" gap="sm">
      <label v-if="tab === 99"> </label>
      <surface id="callout-main-card" variant="toolbar" direction="column" class="card" gap="xs" padding="xs">
        <label role="heading">呼号与音量</label>
        <div direction="column" class="rows" gap="xs">
          <div direction="row" class="row">
            <label class="grow">高度呼号总开关</label>
            <toggle id="callouts-enabled" :value="calloutsEnabled" @change="onCalloutsEnabled" />
          </div>
          <div direction="row" class="row">
            <label class="grow">呼号音量</label>
            <slider id="callout-volume" class="slider" :value="calloutVolume" @change="onCalloutVolume" />
          </div>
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
      </surface>
      <surface id="callout-thresholds-card" variant="toolbar" direction="column" class="card" gap="xs" padding="xs">
        <label role="heading">阈值与音效</label>
        <div direction="column" class="rows" gap="sm">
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
      </surface>
    </div>

    <div v-if="tab === 2" direction="column" class="page fill" gap="sm">
      <label v-if="tab === 99"> </label>
      <surface id="keybind-card" variant="toolbar" direction="column" class="page-card" gap="xs" padding="sm">
        <label role="heading">快捷键</label>
        <div direction="column" class="keybind-body" gap="xs">
          <slot name="keybinds">
            <label>按键列表由宿主编排</label>
          </slot>
        </div>
      </surface>
    </div>

    <div v-if="tab === 3" direction="column" class="page" gap="sm">
      <label v-if="tab === 99"> </label>
      <surface id="about-card" variant="toolbar" direction="column" class="page-card" gap="xs" padding="sm">
        <label role="heading">MCOO FLIGHT SIMULATOR</label>
        <div direction="column" class="about" gap="xs">
          <label>v{{ version }}</label>
          <label>面向 Minecraft 26.2 / Fabric 的客户端飞行模拟整合模组。</label>
          <label>集成 Airbus 高度呼号与 FlightAssistant 飞行辅助。</label>
          <label>支持自动油门、自动驾驶、盲降、航图与导航数据。</label>
          <label>界面由 HiOre 2.0 的 Vue 3 AOT 与 Soft 圆角外观驱动。</label>
          <label>本项目以 GPL-3.0-only 许可发布，不提供任何担保。</label>
          <label>内嵌 FlightAssistant 为 LGPL-3.0-only。</label>
          <label>感谢 FlightAssistant、HiOre 与 Mcoo 社区的测试与反馈。</label>
          <label>作者：RSDPolarbear &amp; McooServers</label>
          <label>Copyright © McooServers</label>
        </div>
      </surface>
    </div>
      </div>
    </div>
  </hub>
</template>

<style scoped>
.shell {
  flex-grow: 1;
  align-items: stretch;
  gap: var(--space-sm);
}
.sidebar {
  width: var(--size-md);
  flex-shrink: 0;
  align-items: center;
}
.rail-block {
  width: var(--size-sm);
  flex-shrink: 0;
  align-items: flex-start;
}
.nav {
  flex-grow: 1;
}
.nav-item {
  width: var(--size-sm);
  height: var(--size-control-lg);
  flex-shrink: 0;
}
.main {
  flex-grow: 1;
  min-width: 0;
  gap: var(--space-sm);
}
.page-head {
  align-items: center;
  justify-content: space-between;
  gap: var(--space-sm);
}
.page-titles {
  flex-grow: 1;
  min-width: 0;
  gap: var(--space-xxs);
}
.hardcore {
  width: var(--size-sm);
  height: var(--size-control-lg);
  flex-shrink: 0;
}
.fa-tabs {
  width: var(--size-panel-min);
  flex-shrink: 0;
}
.grow {
  flex-grow: 1;
}
.page {
  flex-grow: 1;
  min-height: 0;
}
.fill {
  flex-grow: 1;
  min-height: 0;
}
.cards {
  flex-direction: row;
  align-items: flex-start;
  flex-grow: 1;
  min-height: 0;
  gap: var(--space-sm);
}
.card {
  flex-grow: 1;
  flex-shrink: 0;
  width: var(--size-md);
  min-width: 0;
}
.page-card {
  flex-grow: 0;
}
.rows {
  flex-grow: 1;
  justify-content: center;
  gap: var(--space-sm);
}
.row {
  flex-direction: row;
  align-items: center;
  justify-content: space-between;
  height: var(--size-control-lg);
  gap: var(--space-xxs);
  padding-right: var(--space-sm);
}
.slider {
  width: var(--size-sm);
  flex-shrink: 0;
}
.control {
  width: var(--size-sm);
  flex-shrink: 0;
}
.keybind-body {
  flex-grow: 1;
  min-height: 0;
}
.about {
  flex-grow: 1;
  justify-content: flex-start;
  padding: var(--space-xs);
  gap: var(--space-xs);
}
</style>
