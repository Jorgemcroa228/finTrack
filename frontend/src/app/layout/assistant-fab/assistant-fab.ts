import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

/**
 * Fixed shortcut to the AI assistant, bottom-right on every page (spec 009).
 * Without a session the auth guard sends the user to /login.
 */
@Component({
  selector: 'app-assistant-fab',
  imports: [RouterLink],
  templateUrl: './assistant-fab.html',
  styleUrl: './assistant-fab.css',
})
export class AssistantFab {}
