import { bundleManager } from '@kit.AbilityKit'

export function splashShortVersion(versionName: string): string {
  const matched = versionName.match(/\d+\.\d+\.\d+/)
  if (matched !== null && matched.length > 0) {
    const short = matched[0]
    if (short !== undefined && short.length > 0) {
      return short
    }
  }
  const dash = versionName.split('-')
  const plus = dash[0].split('+')
  return plus[0].trim()
}

export function splashVersionLabel(versionName: string, versionCode: number): string {
  return `${splashShortVersion(versionName)} (${versionCode})`
}

export function installedSplashVersionLabel(): string {
  try {
    const info = bundleManager.getBundleInfoForSelfSync(bundleManager.BundleFlag.GET_BUNDLE_INFO_DEFAULT)
    return splashVersionLabel(info.versionName, info.versionCode)
  } catch (_err) {
    return ''
  }
}
