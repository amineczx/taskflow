/** Only a path of this application: the query string must not send the user to another site. */
export function safeReturnUrl(value: string | undefined): string {
  return value?.startsWith('/') && !value.startsWith('//') ? value : '/';
}
