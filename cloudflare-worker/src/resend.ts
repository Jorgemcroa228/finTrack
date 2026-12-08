import type { EmailMessage, Env, FetchFn } from './types';

export const RESEND_URL = 'https://api.resend.com/emails';

/** Sends one email with the Resend REST API. Returns true if Resend accepted it. */
export async function sendEmail(env: Env, message: EmailMessage, fetchFn: FetchFn = fetch): Promise<boolean> {
  const response = await fetchFn(RESEND_URL, {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${env.RESEND_API_KEY}`,
      'Content-Type': 'application/json',
    },
    body: JSON.stringify({
      from: env.EMAIL_FROM,
      to: [message.to],
      subject: message.subject,
      html: message.html,
      text: message.text,
    }),
  });
  return response.ok;
}
