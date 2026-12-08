import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';

import { AssistantFab } from './layout/assistant-fab/assistant-fab';
import { Footer } from './layout/footer/footer';
import { Navbar } from './layout/navbar/navbar';

@Component({
  selector: 'app-root',
  imports: [Navbar, RouterOutlet, Footer, AssistantFab],
  templateUrl: './app.html',
})
export class App {}
