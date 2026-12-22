# IntelliJ Java formatter baseline

Add this `[*.java]` section to `.editorconfig` when a repository has no Java formatter configuration.
It matches the hand-written house style.
Add it only when the user asks for formatter configuration; otherwise apply the rules by hand.
`max_line_length` is the formatter's hard limit; wrap near 120 columns by judgment.
The general sections and `.gitattributes` come from the bootstrap skill's `assets/editorconfig` and `assets/gitattributes`.

```ini
[*.java]
max_line_length = 240
ij_continuation_indent_size = 8
ij_formatter_tags_enabled = true
ij_java_imports_layout = *,|,javax.**,java.**,|,$*
ij_java_class_count_to_use_import_on_demand = 99
ij_java_names_count_to_use_import_on_demand = 8
ij_java_generate_final_locals = true
ij_java_generate_final_parameters = false
ij_java_method_call_chain_wrap = split_into_lines
ij_java_align_multiline_chained_methods = true
ij_java_record_components_wrap = split_into_lines
ij_java_blank_lines_between_record_components = 1
ij_java_method_parameters_wrap = normal
ij_java_throws_list_wrap = on_every_item
ij_java_class_annotation_wrap = split_into_lines
ij_java_method_annotation_wrap = split_into_lines
ij_java_field_annotation_wrap = split_into_lines
ij_java_blank_lines_after_class_header = 0
ij_java_keep_blank_lines_in_code = 2
ij_java_keep_simple_blocks_in_one_line = true
ij_java_keep_simple_lambdas_in_one_line = true
ij_java_doc_add_blank_line_after_description = true
ij_java_doc_add_p_tag_on_empty_lines = true
ij_java_doc_align_param_comments = true
ij_java_doc_use_throws_not_exception_tag = true
```
