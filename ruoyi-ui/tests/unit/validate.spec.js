import {
  isPathMatch,
  isEmpty,
  isHttp,
  isExternal,
  validUsername,
  validURL,
  validLowerCase,
  validUpperCase,
  validAlphabets,
  validEmail,
  isString,
  isArray
} from '@/utils/validate'

describe('validate 工具函数', () => {
  test('路径通配符匹配', () => {
    expect(isPathMatch('/portal/**', '/portal/works/1')).toBe(true)
    expect(isPathMatch('/portal/*', '/portal/works')).toBe(true)
    expect(isPathMatch('/portal/*', '/portal/works/1')).toBe(false)
  })

  test('空值与协议判断', () => {
    expect(isEmpty(null)).toBe(true)
    expect(isEmpty('')).toBe(true)
    expect(isEmpty('undefined')).toBe(true)
    expect(isEmpty('0')).toBe(false)
    expect(isHttp('https://example.com')).toBe(true)
    expect(isHttp('/portal/home')).toBe(false)
    expect(isExternal('mailto:test@example.com')).toBe(true)
    expect(isExternal('/portal/home')).toBe(false)
  })

  test('用户名、URL 和邮箱校验', () => {
    expect(validUsername('admin')).toBe(true)
    expect(validUsername('tester')).toBe(false)
    expect(validURL('https://example.com/path')).toBe(true)
    expect(validURL('not-a-url')).toBe(false)
    expect(validEmail('test@example.com')).toBe(true)
    expect(validEmail('invalid-email')).toBe(false)
  })

  test('字母和类型校验', () => {
    expect(validLowerCase('abc')).toBe(true)
    expect(validLowerCase('Abc')).toBe(false)
    expect(validUpperCase('ABC')).toBe(true)
    expect(validUpperCase('Abc')).toBe(false)
    expect(validAlphabets('Abc')).toBe(true)
    expect(validAlphabets('A1')).toBe(false)
    expect(isString('text')).toBe(true)
    expect(isString(new String('text'))).toBe(true)
    expect(isString(1)).toBe(false)
    expect(isArray([])).toBe(true)
    expect(isArray({})).toBe(false)
  })
})
