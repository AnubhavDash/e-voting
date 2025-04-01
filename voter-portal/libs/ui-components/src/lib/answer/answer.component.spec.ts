/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
import {ComponentFixture, TestBed} from '@angular/core/testing';
import {AnswerComponent} from './answer.component';
import {MockProvider} from "ng-mocks";
import {RadioControlValueAccessor} from "@angular/forms";
import {ElementRef} from "@angular/core";

describe('AnswerComponent', () => {
	let component: AnswerComponent;
	let fixture: ComponentFixture<AnswerComponent>;

	beforeEach(async () => {
		await TestBed.configureTestingModule({
			declarations: [AnswerComponent],
			providers: [MockProvider(RadioControlValueAccessor)]
		}).compileComponents();

		fixture = TestBed.createComponent(AnswerComponent);
		component = fixture.componentInstance;
		fixture.detectChanges();
	});

	it('should create', () => {
		expect(component).toBeTruthy();
	});

	it('should trigger a click on the radio button when the component is clicked', () => {
		const radioButton = {click: jest.fn()} as unknown as HTMLInputElement;
		component.radioControl = {nativeElement: radioButton} as ElementRef<HTMLInputElement>;
		fixture.debugElement.nativeElement.click();
		expect(radioButton.click).toHaveBeenCalledTimes(1);
	});

	it('should trigger a click on the radio button when the component is cliked', () => {
		const radioButton = {click: jest.fn()} as unknown as HTMLInputElement;
		component.radioControl = {nativeElement: radioButton} as ElementRef<HTMLInputElement>;
		fixture.debugElement.nativeElement.click();
		expect(radioButton.click).toHaveBeenCalledTimes(1);
	});
});
