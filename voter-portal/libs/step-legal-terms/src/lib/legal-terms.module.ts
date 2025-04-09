/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
import {CommonModule} from '@angular/common';
import {NgModule} from '@angular/core';
import {TranslateModule} from '@ngx-translate/core';

import {LegalTermsComponent} from './legal-terms/legal-terms.component';
import {FormsModule, ReactiveFormsModule} from '@angular/forms';
import {UiComponentsModule} from "@vp/ui-components";
import {MarkdownPipe} from "e-voting-libraries-ui-kit";

@NgModule({
	imports: [
		CommonModule,
		TranslateModule,
		FormsModule,
		ReactiveFormsModule,
		UiComponentsModule,
		MarkdownPipe,
	],
	declarations: [LegalTermsComponent],
	exports: [LegalTermsComponent],
})
export class LegalTermsModule {
}
