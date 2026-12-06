import { Component, ElementRef, inject, signal, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { apiErrorMessage } from '../../core/api-error';
import { ChatTurn } from '../../core/finance/finance.models';
import { FinanceService } from '../../core/finance/finance.service';

interface Message extends ChatTurn {
  tools?: string[];
}

/** Chat with the Gemini assistant. History lives in memory (lost on reload). */
@Component({
  selector: 'app-assistant-page',
  imports: [FormsModule],
  templateUrl: './assistant.page.html',
  styleUrls: ['../finance.css', './assistant.page.css'],
})
export class AssistantPage {
  private readonly finance = inject(FinanceService);
  private readonly log = viewChild<ElementRef<HTMLElement>>('log');

  static readonly MAX_HISTORY = 10;
  protected readonly examples = [
    '¿Cuánto dinero tengo disponible?',
    '¿Cuánto he gastado este mes?',
    '¿En qué categoría gasto más dinero?',
    '¿Cuáles son mis gastos de alimentación?',
  ];
  protected readonly messages = signal<Message[]>([]);
  protected readonly thinking = signal(false);
  protected readonly error = signal<string | null>(null);
  protected draft = '';

  protected send(text = this.draft): void {
    const message = text.trim();
    if (!message || this.thinking() || message.length > 500) {
      return;
    }
    const history: ChatTurn[] = this.messages()
      .slice(-AssistantPage.MAX_HISTORY)
      .map(({ role, text }) => ({ role, text }));
    this.messages.update((list) => [...list, { role: 'user', text: message }]);
    this.draft = '';
    this.error.set(null);
    this.thinking.set(true);
    this.finance.chat(message, history).subscribe({
      next: (res) => {
        this.messages.update((list) => [...list, { role: 'model', text: res.answer, tools: res.toolsUsed }]);
        this.thinking.set(false);
        queueMicrotask(() => this.log()?.nativeElement.scrollTo?.({ top: 1e6 }));
      },
      error: (err) => {
        this.error.set(apiErrorMessage(err));
        this.thinking.set(false);
      },
    });
  }
}
